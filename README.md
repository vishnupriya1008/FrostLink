# FrostLink
[![FrostLink CI](https://github.com/vishnupriya1008/FrostLink/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/vishnupriya1008/FrostLink/actions/workflows/ci.yml)
[![Container Smoke Test](https://github.com/vishnupriya1008/FrostLink/actions/workflows/container.yml/badge.svg?branch=main)](https://github.com/vishnupriya1008/FrostLink/actions/workflows/container.yml)

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-6DB33F?logo=springboot&logoColor=white)
![React](https://img.shields.io/badge/React-TypeScript-087EA4?logo=react&logoColor=white)
![Amazon DynamoDB](https://img.shields.io/badge/Amazon-DynamoDB-4053D6)
![Docker](https://img.shields.io/badge/Docker-Containerized-2496ED?logo=docker&logoColor=white)
[![Live Demo](https://img.shields.io/badge/Live%20Demo-Open%20Simulator-00875A)](https://frostlink-lbib.onrender.com/)
**A 40-minute delay leaves just enough time to change trains in Delhi. At 41 minutes, three booked legs are affected.**

FrostLink simulates a winter trip from Chennai to Mussoorie. It identifies the first connection a traveller misses, shows which later bookings are affected and compares replacement routes by arrival time, extra fare and transfers.

[Open the simulator](https://frostlink-lbib.onrender.com/) · [View the checks](https://github.com/vishnupriya1008/FrostLink/actions) · [Inspect the timetable](backend/src/main/resources/data/transport-services.json)

[![Five simulated Delhi fog routes. Via Dehradun arrives first at 17:30 for ₹800 extra. A direct service arrives at 20:00 for ₹450, ten hours before the ₹400 overnight bus.](docs/images/delhi-fog.png)](https://frostlink-lbib.onrender.com/)

The demo uses fictional train and bus schedules for 18–20 December 2026. All times are IST and fares are in INR. It does not track live weather, predict delays, check seats or book tickets.

## Try the one-minute test

1. Choose **Delhi fog** to set the extra budget to ₹1,000 and transfer time to 20 minutes.
2. Click **40 min**. The train arrives at 08:40. The traveller is ready at exactly 09:00, with zero minutes to spare.
3. Click **41 min**. The traveller is ready at 09:01. Three booked legs are affected and the simulator offers three alternatives. The earliest arrives at 16:00 for ₹500 extra.
4. Choose **Delhi fog** again. At 90 minutes late, the earliest option arrives at 17:30 for ₹800. The cheapest arrives at 06:00 the next day for ₹400. Saving ₹400 costs 12 hours and 30 minutes.

The minute buttons retain the current budget. Try **Low budget** followed by **41 min** to see why the ₹300 limit changes the result.

## How recovery works

FrostLink subtracts the minimum transfer time from the interval between actual arrival and the next departure. A negative margin means the transfer is missed. A margin of 0–14 minutes triggers a warning. The simulator treats 15 minutes or more as safe.

After the first missed connection, the planner starts a new search at that station. It applies the transfer allowance once and checks departures, budget and the leg limit. The demo allows up to four replacement legs.

The search compares arrival time, extra fare and changes. A route dominates another when it is at least as good on every criterion and better on at least one. Keeping alternatives that offer distinct trade-offs lets a traveller choose between getting there sooner, spending less or changing services fewer times.

[Journey planner](backend/src/main/java/com/frostlink/plan/PlanService.java) · [Search engine](backend/src/main/java/com/frostlink/routing/engine/RouteSearchEngine.java) · [Pareto comparison](backend/src/main/java/com/frostlink/routing/engine/ParetoDominance.java)

## Architecture

React and TypeScript handle the simulation controls. Java 17 and Spring Boot evaluate the itinerary and run the search.

```mermaid
flowchart TD
  Start[Spring Boot startup] --> Mode{DynamoDB enabled?}
  Mode -->|Yes| AWS[Read versioned timetable]
  Mode -->|No| Local[Bundled JSON]
  AWS -->|Read or validation failure| Local
  AWS -->|Valid| Graph[In-memory transport graph]
  Local -->|Valid| Graph
  UI[React simulator] --> Plan[Journey planner]
  Plan --> Check{Missed transfer?}
  Check -->|No| Continue[Continue or monitor]
  Check -->|Yes| Search[Recovery search]
  Graph --> Search
  Search --> Results[Alternatives or no eligible route]
```

**Public deployment.** Render runs one Docker container with Amazon Corretto 17. Spring Boot serves the React build and the REST API from the same origin. The public demo loads a bundled timetable of 15 services across six stations. The first visit after inactivity may take longer.

**Optional Amazon DynamoDB mode.** The Java SDK reads a snapshot at startup. The locally tested configuration uses the Sydney region, table `FrostLinkTimetables` and string partition key `id` with value `winter-2026-v1`. The item stores the JSON array in the string attribute `timetable` and its count in the numeric attribute `serviceCount`.

If the cloud timetable cannot be loaded or validated, the repository tries the bundled schedule. Searches use the in-memory graph. Restart the backend to load a different snapshot or retry DynamoDB. **Refresh status** reports the current source without reloading the graph.

## Run locally

With Docker installed, run from the repository root.

```sh
docker build -t frostlink .
docker run --rm -p 127.0.0.1:10000:10000 frostlink
```

Open [localhost:10000](http://localhost:10000). No AWS account is required for this mode.

For development on Windows, use Java 17 and Node.js 24. Run these blocks in separate PowerShell windows from the repository root.

```powershell
Set-Location backend
$env:FROSTLINK_DYNAMODB_ENABLED = "false"
.\mvnw.cmd spring-boot:run
```

```powershell
Set-Location frontend
npm ci
npm run dev
```

Open [the Vite app](http://127.0.0.1:5173/). Its API proxy expects Spring Boot on port 8080.

To use an existing DynamoDB table, authenticate with a temporary AWS profile that can read the snapshot. Set these variables in the backend terminal in place of the disabled setting above, then run `.\mvnw.cmd spring-boot:run` again.

```powershell
$env:AWS_PROFILE = "frostlink"
$env:AWS_REGION = "ap-southeast-2"
$env:FROSTLINK_DYNAMODB_ENABLED = "true"
```

## Verification

[Container smoke test](.github/workflows/container.yml) · [Fallback tests](backend/src/test/java/com/frostlink/routing/repository/TransportRepositoryFallbackTest.java) · [Route search tests](backend/src/test/java/com/frostlink/routing/engine/RouteSearchEngineTest.java)

Run the backend suite from the backend directory with `.\mvnw.cmd clean verify`. The recorded offline build passed 54 tests and skipped the opt-in AWS connectivity test. With an authenticated profile and permission to describe the table, set `FROSTLINK_AWS_TESTS=true` to include that test.

The 13 repository resilience tests use a simulated reader. A separate two-instance check compared the cloud-backed planner with a server configured to request a missing snapshot. All five presets produced matching decisions and route alternatives.

| Preset | Expected result |
|---|---|
| On time | All three connections reachable |
| Tight transfer | Five minutes spare in Delhi |
| Delhi fog | Five routes from Delhi |
| Haridwar delay | One direct route for ₹250 extra |
| Low budget | No eligible route within ₹300 |

CI also runs the TypeScript and Vite build and tests the packaged container. The container check verifies health, the frontend bundle, network counts and the Delhi fog response.

## API

| Method | Path | Purpose |
|---|---|---|
| GET | [/actuator/health](https://frostlink-lbib.onrender.com/actuator/health) | Application health |
| GET | [/api/v1/recovery/network](https://frostlink-lbib.onrender.com/api/v1/recovery/network) | Timetable source and counts |
| POST | `/api/v1/journeys/plan` | Analyse a booking and recover a missed connection |
| POST | `/api/v1/connections/analyze` | Evaluate one transfer |
| POST | `/api/v1/recovery/search` | Search for replacement routes |

Try the [Delhi fog request](frontend/src/demo.json) from the repository root.

```powershell
Invoke-RestMethod -Method Post -Uri "https://frostlink-lbib.onrender.com/api/v1/journeys/plan" -ContentType "application/json" -InFile ".\frontend\src\demo.json" | ConvertTo-Json -Depth 15
```

## Event and acknowledgements

Built for **AWS Winter Hacks 2026 Bharat Builds Tour by WeMakeDevs**, inspired by the Fog Mode challenge.

### Development disclosure

I used ChatGPT for design discussion, code and test generation, debugging, deployment guidance and documentation. I ran the application, tested the scenarios, configured AWS and deployed the demo. The route recommendations come from the Java search algorithm.
