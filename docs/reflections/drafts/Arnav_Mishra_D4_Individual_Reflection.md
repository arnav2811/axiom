# D4 • Arnav Mishra • Pre-sprint draft

## When should a save count?

I asked for the rubric to be mapped before implementation. D3’s storage design gave me a testable question. Could a convincing preview conceal a failed write?

The AI-assisted build exercised the failure path. When file replacement was blocked, the draft remained editable and two previous records survived. That gave D3’s storage interface a practical purpose. It also exposed a limit of my checklist. A passing test cannot tell me whether someone understands how to recover.

## How I would review it

Nielsen’s error recovery principle [1] suggests a sharper review question. Can someone explain what was saved and what to do next? I would ask Keshav to try the failed journey without instructions, record his interpretation and repeat after revising the message. I would leave acceptance open until that review.

## References

[1] Jakob Nielsen. 1994. Enhancing the explanatory power of usability heuristics. In Proceedings of CHI ’94, 152–158.
