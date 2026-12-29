package exhibit;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static exhibit.Publishing.*;
import static exhibit.Publishing.Channel.*;
import static exhibit.Publishing.Policy.*;
import static exhibit.Publishing.Reason.*;
import static exhibit.Publishing.Verdict.*;


public final class Verify {

    // 預期資料由規格直接列舉。核對時不借用產品的 predicate 或嚴重程度欄位。
    record Base(boolean permission, boolean matched, boolean credit, Set<Reason> expected, Verdict verdict) {}

    static final List<Base> bases = List.of(
            new Base(true,  true,  true,  Set.of(), PASS),
            new Base(true,  true,  false, Set.of(CREDIT_PENDING), REVIEW),
            new Base(true,  false, true,  Set.of(APPROVAL_MISMATCH), DENY),
            new Base(true,  false, false, Set.of(APPROVAL_MISMATCH, CREDIT_PENDING), DENY),
            new Base(false, true,  true,  Set.of(NO_PERMISSION), DENY),
            new Base(false, true,  false, Set.of(NO_PERMISSION, CREDIT_PENDING), DENY),
            new Base(false, false, true,  Set.of(NO_PERMISSION, APPROVAL_MISMATCH), DENY),
            new Base(false, false, false, Set.of(NO_PERMISSION, APPROVAL_MISMATCH, CREDIT_PENDING), DENY));

    record Format(Channel channel, Media media, Set<Reason> v1, Set<Reason> v2) {}

    static final List<Format> formats = List.of(
            new Format(INTERNAL, new Article(), Set.of(), Set.of()),
            new Format(INTERNAL, new Video(true), Set.of(), Set.of()),
            new Format(INTERNAL, new Video(false), Set.of(), Set.of()),
            new Format(INTERNAL, new Unclassified(), Set.of(UNKNOWN_MEDIA), Set.of(UNKNOWN_MEDIA)),
            new Format(PUBLIC, new Article(), Set.of(), Set.of()),
            new Format(PUBLIC, new Video(true), Set.of(), Set.of()),
            new Format(PUBLIC, new Video(false), Set.of(), Set.of(CAPTION_PENDING)),
            new Format(PUBLIC, new Unclassified(), Set.of(UNKNOWN_MEDIA), Set.of(UNKNOWN_MEDIA)));

    static void check(boolean ok, String label) {

        if (!ok) {
            throw new AssertionError(label);
        }
    }

    static int rank(Verdict verdict) {

        return switch (verdict) {
            case PASS -> 0;
            case REVIEW -> 1;
            case DENY -> 2;
        };
    }

    static Facts input(Base b, Format m) {

        var current = new Edition("poster", 8, m.channel());
        // 核准紀錄可由另一個來源重建，內容相同時也可能是不同物件。
        var approved = new Edition("poster", b.matched() ? 8 : 7, m.channel());

        return new Facts(current, Optional.of(approved), b.permission(), b.credit(), m.media());
    }

    static Decision verify(Base b, Format m, Policy version, Set<Reason> extra) {

        var facts = input(b, m);
        var expected = new HashSet<>(b.expected());
        expected.addAll(extra);
        var want = b.verdict() == PASS && !extra.isEmpty() ? REVIEW : b.verdict();
        var actual = decide(facts, version);
        var label = b + " / " + m + " / " + version;

        check(actual.facts().equals(facts) && actual.policy() == version, "lost evidence " + label);
        check(actual.reasons().equals(expected), "reasons " + label + " got " + actual.reasons());
        check(actual.verdict() == want, "verdict " + label + " got " + actual.verdict());
        check(actual.equals(decide(facts, version)), "replay " + label);
        var ready = new Ready(facts, version);
        var transition = request(ready, "req-1");

        if (want == PASS) {
            var command = new Publish(facts.current(), version, "req-1");
            check(transition.equals(new Transition(new Pending(command), Optional.of(command))), "intent " + label);
        } else {
            check(transition.equals(new Transition(ready, Optional.empty())), "unexpected intent " + label);
        }

        return actual;
    }

    // 刻意模擬錯誤的化簡。V2 唯一新增的檢核只在 V1 通過後才執行。
    static Decision checkCaptionsOnlyAfterPass(Decision before) {

        var facts = before.facts();

        if (before.verdict() == PASS && facts.current().channel() == PUBLIC
                && facts.media() instanceof Video video && !video.captionsConfirmed()) {

            return new Decision(facts, V2, Set.of(CAPTION_PENDING));
        }

        return new Decision(facts, V2, before.reasons());
    }

    static void verifyMatrix() {

        int inputs = 0;
        int reasonsChanged = 0;
        int decisionsChanged = 0;
        int missedCaptions = 0;
        var distinct = new HashSet<Facts>();
        check(EnumSet.allOf(Policy.class).equals(Set.of(V1, V2)), "extend the policy matrix");
        check(EnumSet.allOf(Channel.class).equals(Set.of(INTERNAL, PUBLIC)), "extend the channel matrix");

        for (var b : bases) {
            for (var m : formats) {
                var before = verify(b, m, V1, m.v1());
                var after = verify(b, m, V2, m.v2());
                check(distinct.add(before.facts()), "duplicate row");
                check(after.reasons().containsAll(before.reasons()), "lost reason");
                check(rank(after.verdict()) >= rank(before.verdict()), "weakened decision");

                var shortcut = checkCaptionsOnlyAfterPass(before);
                check(shortcut.verdict() == after.verdict(), "shortcut changed verdict for " + before.facts());

                if (!shortcut.reasons().equals(after.reasons())) {
                    var missing = new HashSet<>(after.reasons());
                    missing.removeAll(shortcut.reasons());
                    check(missing.equals(Set.of(CAPTION_PENDING)) && after.reasons().containsAll(shortcut.reasons()),
                            "unexpected shortcut difference for " + before.facts());
                    missedCaptions++;
                }

                if (!after.reasons().equals(before.reasons())) {
                    reasonsChanged++;
                }

                if (after.verdict() != before.verdict()) {
                    decisionsChanged++;
                    System.out.println("Changed verdict " + before.verdict() + " -> " + after.verdict()
                            + " for " + before.facts());
                }
                inputs++;
            }
        }
        check(inputs == 64 && reasonsChanged == 8 && decisionsChanged == 1, "unexpected impact");
        check(missedCaptions == 7, "unexpected missed captions " + missedCaptions);
        System.out.println("PASS 64 inputs x 2 policies | 8 reason sets changed | 1 verdict changed");
        System.out.println("PASS shortcut comparison | 7 reason sets missed | 0 verdicts changed");
    }

    static void verifyBoundaries() {

        var edition = new Edition("poster", 8, PUBLIC);
        for (var approved : List.of(Optional.<Edition>empty(), Optional.of(new Edition("other", 8, PUBLIC)),
                Optional.of(new Edition("poster", 8, INTERNAL)))) {
            var facts = new Facts(edition, approved, true, true, new Article());
            check(decide(facts, V2).reasons().equals(Set.of(APPROVAL_MISMATCH)), "approval scope");
        }

        var ready = new Ready(new Facts(edition, Optional.of(edition), true, true, new Article()), V2);
        var sent = request(ready, "first");
        var command = sent.intent().orElseThrow();
        var pending = sent.next();

        check(observe(pending, command, Receipt.CONFIRMED).equals(new Published(command)), "confirmation");
        var uncertain = observe(pending, command, Receipt.UNKNOWN);
        check(uncertain.equals(new Uncertain(command)), "unknown outcome");
        var published = observe(uncertain, command, Receipt.CONFIRMED);
        check(published.equals(new Published(command)), "reconciliation");
        for (var state : List.of(pending, uncertain, published)) {
            check(request(state, "second").equals(new Transition(state, Optional.empty())), "duplicate");
            for (var other : List.of(new Publish(edition, V2, "other"), new Publish(edition, V1, "first"),
                    new Publish(new Edition("poster", 7, PUBLIC), V2, "first"))) {
                check(observe(state, other, Receipt.CONFIRMED).equals(state), "foreign receipt");
            }
        }

        check(observe(published, command, Receipt.UNKNOWN).equals(published), "late unknown receipt");
        check(observe(published, command, Receipt.CONFIRMED).equals(published), "same receipt twice");
        check(observe(ready, command, Receipt.CONFIRMED).equals(ready), "no matching request");
        check(request(ready, "first").equals(sent), "replaying the same input must reproduce the same intent");
        System.out.println("PASS approval scope, command identity, duplicate request, uncertain outcome, replay");
    }

    public static void main(String[] args) {

        verifyMatrix();
        verifyBoundaries();
    }
}
