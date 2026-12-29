package exhibit;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;


final class Publishing {

    enum Channel { INTERNAL, PUBLIC }
    enum Policy { V1, V2 }
    enum Verdict { PASS, REVIEW, DENY }
    enum Severity { REVIEW, DENY }

    enum Reason {
        NO_PERMISSION(Severity.DENY),
        APPROVAL_MISMATCH(Severity.DENY),
        CREDIT_PENDING(Severity.REVIEW),
        UNKNOWN_MEDIA(Severity.REVIEW),
        CAPTION_PENDING(Severity.REVIEW);

        final Severity severity;

        Reason(Severity severity) {

            this.severity = severity;
        }
    }

    sealed interface Media permits Article, Video, Unclassified {}

    record Article() implements Media {}
    record Video(boolean captionsConfirmed) implements Media {}
    record Unclassified() implements Media {}

    record Edition(String item, int revision, Channel channel) {

        Edition {

            Objects.requireNonNull(channel);

            if (item.isBlank() || revision < 1) {
                throw new IllegalArgumentException("Invalid edition");
            }
        }
    }

    // 外層將同一次判斷需要的事實固定下來。範例只模擬已核對的輸入。
    record Facts(Edition current, Optional<Edition> approved, boolean mayPublish,
                 boolean creditConfirmed, Media media) {

        Facts {

            Objects.requireNonNull(current);
            Objects.requireNonNull(approved);
            Objects.requireNonNull(media);
        }
    }

    record Decision(Facts facts, Policy policy, Set<Reason> reasons) {

        Decision {

            reasons = Set.copyOf(reasons);
        }

        Verdict verdict() {

            if (reasons.stream().anyMatch(r -> r.severity == Severity.DENY)) {

                return Verdict.DENY;
            }

            return reasons.isEmpty() ? Verdict.PASS : Verdict.REVIEW;
        }
    }

    record Restriction<T>(Reason reason, Predicate<T> applies) {}

    private static final List<Restriction<Facts>> common = List.of(
            new Restriction<>(Reason.NO_PERMISSION, f -> !f.mayPublish()),
            new Restriction<>(Reason.APPROVAL_MISMATCH, f -> !f.approved().equals(Optional.of(f.current()))),
            new Restriction<>(Reason.CREDIT_PENDING, f -> !f.creditConfirmed()));

    // 這個函數只能從參數看見影片的字幕事實。
    private static final Map<Policy, Function<Video, Set<Reason>>> publicVideo = Map.of(
            Policy.V1, video -> Set.of(),
            Policy.V2, video -> video.captionsConfirmed() ? Set.of() : Set.of(Reason.CAPTION_PENDING));

    private static Set<Reason> checkMedia(Media media, Channel channel, Policy policy) {

        return switch (media) {
            case Unclassified ignored -> Set.of(Reason.UNKNOWN_MEDIA);
            case Article ignored -> Set.of();
            case Video video -> switch (channel) {
                case INTERNAL -> Set.of();
                case PUBLIC -> publicVideo.get(policy).apply(video);
            };
        };
    }

    static Decision decide(Facts facts, Policy policy) {

        Objects.requireNonNull(policy);
        var reasons = common.stream().filter(rule -> rule.applies().test(facts)).map(Restriction::reason);
        var media = checkMedia(facts.media(), facts.current().channel(), policy);

        return new Decision(facts, policy,
                Stream.concat(reasons, media.stream()).collect(Collectors.toUnmodifiableSet()));
    }

    // 下列為獨立的狀態轉換示範。沒有呼叫任何發布服務。
    sealed interface State permits Ready, Pending, Uncertain, Published {}

    record Ready(Facts facts, Policy policy) implements State {}
    record Pending(Publish command) implements State {}
    record Uncertain(Publish command) implements State {}
    record Published(Publish command) implements State {}

    record Publish(Edition edition, Policy policy, String requestId) {

        Publish {

            if (requestId.isBlank()) {
                throw new IllegalArgumentException("Missing request ID");
            }
        }
    }

    record Transition(State next, Optional<Publish> intent) {}

    static Transition request(State state, String requestId) {

        if (state instanceof Ready ready && decide(ready.facts(), ready.policy()).verdict() == Verdict.PASS) {
            var command = new Publish(ready.facts().current(), ready.policy(), requestId);

            return new Transition(new Pending(command), Optional.of(command));
        }

        return new Transition(state, Optional.empty());
    }

    enum Receipt { CONFIRMED, UNKNOWN }

    static State observe(State state, Publish command, Receipt receipt) {

        return switch (state) {
            case Pending p when p.command().equals(command) -> switch (receipt) {
                case CONFIRMED -> new Published(command);
                case UNKNOWN -> new Uncertain(command);
            };
            case Uncertain u when u.command().equals(command) && receipt == Receipt.CONFIRMED ->
                    new Published(command);
            default -> state;
        };
    }
}
