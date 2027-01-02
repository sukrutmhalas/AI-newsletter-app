# Next Word

**Next Word is an Android app for staying up to date with AI in a few minutes a day.** It covers:

- **What is happening:** one main story a day, weekends included, and why it matters at work, instead of a flood of headlines
- **Which AI models lead:** the top models, how they score on benchmarks, and which ones you can download
- **How the AI companies are doing:** their share prices, and the likely reasons behind the big moves
- **What it all means:** AI concepts in plain language, on a learning path, a map and a quiz
- **How to use it well:** one best practice a day that builds only on concepts the reader already knows

<table>
<tr>
<td align="center" valign="top" width="33%"><img src="docs/screenshots/path.png" width="240" alt="Path tab with the next concept to learn"><br><b>Path</b><br>One next step at a time</td>
<td align="center" valign="top" width="33%"><img src="docs/screenshots/today.png" width="240" alt="Today tab with a sample edition"><br><b>Today</b><br>One short edition a day</td>
<td align="center" valign="top" width="33%"><img src="docs/screenshots/map.png" width="240" alt="Map tab with concepts joined by lines"><br><b>Map</b><br>How the concepts connect</td>
</tr>
<tr>
<td align="center" valign="top" width="33%"><img src="docs/screenshots/quiz.png" width="240" alt="Quiz question that asks how sure you are of your answer"><br><b>Quiz</b><br>It asks how sure you are</td>
<td align="center" valign="top" width="33%"><img src="docs/screenshots/models.png" width="240" alt="Models tab with a bar chart of sample scores"><br><b>Models</b><br>Open and closed models compared</td>
<td align="center" valign="top" width="33%"><img src="docs/screenshots/shares.png" width="240" alt="Shares tab with the biggest days numbered"><br><b>Shares</b><br>Why the big days happened</td>
</tr>
</table>

> **This repository is a demo.** Its news, companies, model scores and share prices are invented. The concepts, the quiz and the best practices are real. The full version runs on my own phone with real news. It stays private, because the articles, posts and price data belong to others.

## Try it

**On an Android phone (Android 13 or newer):** download [next-word-demo-1.4.apk](install/next-word-demo-1.4.apk) and open it. Android warns about apps from outside its store, so you have to allow the installation. The demo needs no account, has no network permission and keeps your progress on the phone.

**In a browser:** with Node, Playwright and Python 3, run `node tools/screenshots.cjs --serve`.

## From the first 34 concepts to one new one a day

The 34 concepts are only the start. They give anyone who isn't well versed in AI a place to begin their learning journey, from “What is machine learning?” to agents and AI law.

Once a reader has caught up with those, the app adds one new concept every day, weekends included, so their knowledge keeps growing. Each one comes with a place on the map and three quiz questions. If five new ones are waiting unread, it pauses until the reader catches up.

**In the demo:** seven concepts are prepared and come out one a day by the [same rule](web/daily.js). You don’t have to finish the first 34 to see it. Tap “Skip ahead and see it” at the bottom of the Path tab, and “Back to where I was” returns you to your own progress.

**In my own version:** an AI agent picks each new concept from the news or from what is useful at work, and a script checks it before it is added. It starts the morning after I finish the first 34, so no real one has been added yet.

## Why I built it

I wanted to stay up to date with what happens in AI, mainly for process automation. Newsletters gave me more to read, but not more understanding. So I set these requirements:

| Decision | What it led to |
|---|---|
| Guide me, don’t bombard me | One main story a day, a learning path with one next step, and a line that says when an edition can be skipped |
| About two hours a week | 10 to 15 minutes a day and one longer session with the quiz |
| Nothing I learn should get lost | Every concept has a place on a map. The map shows only the main lines, because showing all of them was too cluttered |
| Test me | Three questions per concept: what it means, how it differs, and how to use it at work |
| Give me advice I can follow | The best practice of the day names the concepts it builds on. An edition leaves it out when there is nothing to build on yet |
| Tell me how fresh the numbers are | The Models and Shares tabs start with the day they were last updated |
| Show why a share price moved | The biggest days of any period are numbered, each with a likely reason and its source, or “no clear reason was reported” |
| Everything inside the app | All screens work without a connection, and only sources open in the browser |
| Works while my laptop is off | The daily run happens in the cloud |

### What an audit changed

In January 2027 I had Claude check the whole app, and picked these improvements from its list:

- **The quiz asks how sure you are.** A lucky guess comes back the next day, and a wrong answer you were sure about comes first. A concept counts as known only when all its questions were right on two separate days and no review is overdue.
- **The Path tab says what is due.** Questions return after 1, 3, 7, 14 and 30 days.
- **News shows how solid it is.** Items can be marked as reported, opinion or speculation, sources carry their date, and “Why it matters” is labelled as the AI’s own reading.
- **The Models tab helps to choose.** It suggests which model to try first for which job.

## How the full version works

```mermaid
flowchart LR
  A[Every morning:<br>an AI agent runs] --> B[Reads news, papers<br>and closing prices]
  B --> C[Writes the edition<br>for the next open concept]
  C --> D[Checks and publishes<br>to a private repository]
  D --> E[App fetches<br>what changed]
  E --> F[Alert on the phone]
  F --> G[Ticks and quiz answers]
  G --> H[Private backup]
  H -.->|what to teach next| C
```

A few parts I find worth a look:

- **The agent’s output is checked by ordinary code.** The app shows an edition only when its checksum matches the published list, and a half-written edition is [refused before it is published](tools/build.py). In the full version, a script refuses share prices with a gap, a missing company or a jump of more than 25%. A new concept needs a source, a link to one the reader knows and [three complete questions](tools/add-concept.mjs).
- **Each key can do one thing.** The app has one key that can only read editions and another that can only save progress. It tests the first one and [refuses it if it can also write](app/src/connected/java/app/nextword/Sync.java). Both are [encrypted on the phone](app/src/connected/java/app/nextword/Keys.java).
- **A late edition is not silent.** The app looks every ten minutes from 7:35. If nothing has arrived by 9:00, it says so once, then keeps looking every hour until 13:00. In the full version, a second scheduled check finishes an edition that the first run left undone. The [time rules](app/src/main/java/app/nextword/Schedule.java) are separate from Android and [tested](app/src/test/java/app/nextword/ScheduleTest.java), including clock changes and other time zones.
- **Delivered content can’t touch progress.** The app [accepts only known file names](app/src/main/java/app/nextword/Store.java), and the reader’s own marks are not among them.

## How AI was used

I built this with Claude, an AI model made by Anthropic, and I want to be open about that.

- **Claude** wrote the code, the concept texts, the quiz, the sample content and this README. In the full version it also writes the daily editions.
- **I** decided what the app is for and how it should behave, chose between the options, used it on my own phone, and sent things back when they were cluttered, too much or not visible inside the app.

Before you rely on a concept text, follow its source link. AI can be wrong.

## What is in here

| Place | What it is |
|---|---|
| `app/` | The Android app in Java, without outside libraries. `demo` holds sample content only. `connected` adds the GitHub code |
| `web/` | The screens, in plain HTML, CSS and JavaScript |
| `content/` | Concepts, quiz questions, learning path, sample editions and the demo’s seven daily concepts |
| `tools/` | Scripts that put the pages together, invent the sample prices, take the screenshots, check new concepts and prepare a repository for the connected build |
| `install/` | The demo, ready to install |

## Build it yourself

You need Java 17 or newer, Gradle 8.14, Python 3 and the Android 36 tools.

```
gradle testDemoReleaseUnitTest installDemoDebug
```

For your own daily version, set your two repositories in `gradle.properties`, fill the first one with `node tools/publish.mjs <folder>`, push it and build `assembleConnectedRelease`. The app then asks for the two keys. For a new concept a day, `tools/add-concept.mjs` says when one is due and adds it. The demo and the connected app can be installed side by side.

## Licence

Code and texts are under the [MIT licence](LICENSE). The font and the sources are listed in [CREDITS.md](CREDITS.md).
