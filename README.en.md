# Designing Verifiable Business Logic

Discussion draft v0.1 · [繁體中文全文](README.md)

A museum approved revision 7 of a video. An editor replaced it with revision 8 and has yet to confirm the captions. Publication is already blocked. Should the system still check the captions?

If the editor wants to fix every problem in one round, stopping at the first rejection leaves work off the list. **How far we can simplify a rule depends on which answers we need to preserve.**

[Run the example](examples/java/) · [Read the derivation in Chinese](docs/logical-simplification.md) · [Submit a counterexample](https://github.com/Jeff-dr-Tsai/verifiable-business-logic/issues/new?template=counterexample.md)

## Eight scenarios, one caption rule

V2 adds a review reason for public videos with unconfirmed captions. Hold those facts fixed and vary permission, approval match and credit confirmation. Each of the eight combinations gains the same reason. None loses an existing reason. The caption check can ignore those three inputs, even though the overall decision still needs them.

Cross those eight combinations with eight channel and media cases. The resulting 64 inputs let us ask two different questions.

| Comparison | Different reason sets | Different verdicts |
| --- | ---: | ---: |
| Policy change from V1 to V2 | 8 | 1 |
| V2 vs. checking captions only after a V1 pass | 7 | 0 |

The shortcut gets all 64 verdicts right and misses seven corrections. The Java example reproduces both comparisons against a finite set of cases.

Start by drawing a boundary around the question. It might cover one caption rule or an entire authorization system.

> Enumerate cases to understand the problem. Use mathematics to derive a solution. Return to the cases to verify it.

We first define the mathematical function a business rule should compute. We can then compare a plain conditional, a Strategy, a SQL query or a composition of functions against that definition. A counterexample can reveal either a missing fact or a condition we removed too early.

## One program, different paths to understanding it

A multi-speed gearbox solves a real engineering problem. Change the power source and a single reduction ratio may meet the same needs. The question for a team that now works with AI is similar. **What constraint led us to introduce this layer, and who would take over its responsibilities if we removed it?**

An editor might begin with “Why did my list of corrections grow?” An AI assistant with access to code and tests can start at the modified rule and trace which inputs reach it and which outputs change. Either reader can use either approach. Both should be able to explain the same concrete case.

Functional thinking gives them something precise to compare. A policy can be a value that produces a function. Apply two policies to the same facts, keep both decisions and compare the evidence.

```java
static Function<Facts, Decision> under(Policy policy) {

    return facts -> decide(facts, policy);
}
```

Composing `under(policy).andThen(Decision::verdict)` gives a narrower answer. That projection hides seven of the eight changes in this example because the reasons changed while the verdict stayed the same. The [full essay in Traditional Chinese](docs/functional-thinking.md) explores when to choose a function, combine independent checks, or carry state forward in order.

## The proposal

| Principle | Review question |
| --- | --- |
| Data First | Which histories should produce different answers? Can our data tell them apart? |
| Pure Function | Could we replay a decision with its original inputs and policy? |
| Function Dispatch | Which behavior applies, and what happens for an unknown input? |
| Composition | May we reorder the checks? What if two match or the same event occurs twice? |
| Explicit State | What do we know between a request and confirmation of its outcome? |
| Change Isolation | Where may this change affect a verdict, a reason or an external action? |

The proposal combines familiar practices in a reviewable contract. Teams can keep existing domain objects, strategies, factories, commands and infrastructure. The goal is to let a new contributor, human or AI, predict the effects of a change and give someone else a way to challenge that prediction.

## Self-containment and self-consistency

> **Please don't SWARM IT just to return a boolean.**

You ask, “Can we publish this video?” A swarm of AI agents traces every call and comes back with “No.” You ask, “Why?” Off they go again.

**Self-containment.** The application gathers the facts and fixes the policy version before calling `decide(facts, policy)`. To explain yesterday’s decision, replay the saved inputs with yesterday’s rules. There is no need to look up today’s permissions or settings.

**Self-consistency.** A `Decision` keeps the facts, policy version and reasons. The reasons determine the verdict. Fixing the captions cannot make approval for revision 7 apply to revision 8.

**Local reasoning.** Give that decision to a colleague or an AI. Can they explain why publication was blocked and what would change the verdict using just that evidence and the relevant rules? A faulty rule can reproduce the same mistake every time, so check it against [independent cases](docs/verification.md).

## Run one example

Run from the repository root with JDK 21 or newer. The example has no external dependencies.

```shell
javac --release 21 -encoding UTF-8 -d out examples/java/exhibit/Publishing.java examples/java/exhibit/Verify.java
java -cp out exhibit.Verify
```

[Publishing.java](examples/java/exhibit/Publishing.java) computes a decision, a set of reasons and a separate state transition. [Verify.java](examples/java/exhibit/Verify.java) checks the implementation against two manually specified tables. It prints the input whose verdict changed, followed by three summaries.

```text
PASS 64 inputs x 2 policies | 8 reason sets changed | 1 verdict changed
PASS shortcut comparison | 7 reason sets missed | 0 verdicts changed
PASS approval scope, command identity, duplicate request, uncertain outcome, replay
```

The second line confirms that the test detected the expected omissions in a deliberately flawed shortcut. The example never publishes real content. Stale data, concurrent writers and delivery failures need separate checks.

Try replacing the verdict function with one that always denies publication. It still satisfies “adding restrictions cannot relax a decision.” A simple positive example catches the error. Properties and independent expected outcomes cover different mistakes.

## Open questions

When is the smallest adequate model a single method? How should explicit exceptions interact with independent restrictions? Can a developer or AI predict which decisions will change without reading the entire application? We welcome minimal counterexamples and simpler alternatives. This is a proposal for discussion. It makes no measured claim about AI productivity.

Further reading in Traditional Chinese covers [the model](docs/model.md), [verification](docs/verification.md), [adoption and related work](docs/adoption.md) and [ways to contribute](CONTRIBUTING.md). The examples are fictional. The draft was developed through human and AI collaboration.

## License

The research documents and sample code are available under the [MIT License](LICENSE).
