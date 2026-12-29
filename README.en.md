# Designing Verifiable Business Logic

Discussion draft v0.1 · [繁體中文全文](README.md)

An editor approved revision 7 of an exhibition video. The file was then replaced with revision 8. A dashboard still reads “Approved.” Which revision may the museum publish?

Two histories can produce the same screen and require different decisions. If the stored data erased that difference, even a perfect implementation of the current query cannot recover it. Start by identifying the smallest fact that distinguishes the histories.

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

## Run one example

A fictional museum publishes articles and videos internally or to a public website. V2 adds a review requirement for public videos with unconfirmed captions. The new rule cannot clear an existing objection.

Run from the repository root with JDK 21 or newer. The example has no external dependencies.

```shell
javac --release 21 -encoding UTF-8 -d out examples/java/exhibit/Publishing.java examples/java/exhibit/Verify.java
java -cp out exhibit.Verify
```

[Publishing.java](examples/java/exhibit/Publishing.java) computes a decision, a set of reasons and a separate state transition. [Verify.java](examples/java/exhibit/Verify.java) declares expected results with two independent tables. Of 64 input combinations, 8 gain a reason and only 1 changes verdict. The exercise covers this finite input model. A real system also needs to handle stale data, concurrent writers and delivery failures.

Try replacing the verdict function with one that always denies publication. It still satisfies “adding restrictions cannot relax a decision.” A simple positive example catches the error. Properties and independent expected outcomes cover different mistakes.

## Open questions

When is the smallest adequate model a single method? How should explicit exceptions interact with independent restrictions? Can a developer or AI predict which decisions will change without reading the entire application? We welcome minimal counterexamples and simpler alternatives. This is a proposal for discussion. It makes no measured claim about AI productivity.

Further reading in Traditional Chinese covers [the model](docs/model.md), [verification](docs/verification.md), [adoption and related work](docs/adoption.md) and [ways to contribute](CONTRIBUTING.md). The examples are fictional. The draft was developed through human and AI collaboration.
