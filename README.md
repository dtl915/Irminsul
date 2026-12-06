# Project Name
Irminsul

## Team Information

### Team Members
- Tianle Duan
- Claire Xiang
- Kehan Li
---

## Project Description

### Domain

Irminsul is a JavaFX desktop study assistant that turns any topic a student wants to learn into a navigable graph of concepts, generated on demand by an LLM. The student starts from one concept and gets a short overview, the 3–5 concepts it builds on (its prerequisites) and its 3–5 sub-concepts, and expands whichever concept they want next, broad or deep. The app tracks what the student has visited and mastered, and every concept has its own conversation for follow-up questions.

The full specification is in [`docs/Concept-Graph Study Assistant — MVP Spec.md`](docs/Concept-Graph%20Study%20Assistant%20%E2%80%94%20MVP%20Spec.md).

---

## User Stories

### User Story 1 — Start a topic (Kehan Li)

As a learner, I want to type a concept I want to learn and get a starting map of what it builds on and what it leads to, so that I can see where it fits before I start. (UC-1)

### User Story 2 — Explore the map (Kehan Li)

As a learner, I want to expand any concept on the map one level, open it to read a short overview, and ask for a fresh overview when it isn't clear, so that I can go broad or deep at my own pace. (UC-2, UC-3, UC-4)

### User Story 3 — Ask follow-up questions (Kehan Li)

As a learner, I want to ask follow-up questions about a concept, so that I can clear up what its overview doesn't explain. (UC-10)

### User Story 4 — Shape the map (Claire Xiang)

As a learner, I want to rename concepts, add a sub-concept the AI missed, and delete a branch I don't need after seeing exactly what will be removed, so that the map matches how I learn. (UC-5, UC-6, UC-7)

### User Story 5 — Never lose work (Claire Xiang)

As a learner, I want every change to be saved automatically, so that I never lose my map. (UC-12)

### User Story 6 — Track progress (Tianle Duan)

As a learner, I want to mark concepts as mastered and see each concept's progress on the map, so that I know what I still need to study. (UC-8)

### User Story 7 — Come back later (Tianle Duan)

As a learner, I want to resume any of my saved topics, with each concept's past questions, so that I can study over several sessions. (UC-9, UC-13, UC-14)

### User Story 8 — Use my own AI provider (Tianle Duan)

As a learner, I want to enter my own AI provider and API key once, so that the app works with the service I choose. (UC-11)

---

## Use Cases

The full use cases are in [`docs/irminsul_use_cases_specification.md`](docs/irminsul_use_cases_specification.md).

| ID | Use Case |
|----|----------|
| UC-1 | Create a New Topic from a Root Concept |
| UC-2 | Expand a Concept Node (One Level) |
| UC-3 | Open an Expanded Concept Node (View & Mark Visited) |
| UC-4 | Regenerate a Concept's Overview |
| UC-5 | Rename a Concept Node |
| UC-6 | Manually Add a Child Concept |
| UC-7 | Delete a Concept Node |
| UC-8 | Toggle Mastery of a Concept Node |
| UC-9 | Open a Node Conversation (Load History) |
| UC-10 | Ask a Follow-up Question |
| UC-11 | Configure API Settings |
| UC-12 | Persist the Topic Graph (Autosave) |
| UC-13 | Load a Saved Topic (Resume) |
| UC-14 | Initialize Application Workspace & Manage Storage Locks |

---

## Minimal Viable Product (MVP)

| Team Member | MVP Use Case |
|-------------|--------------|
| Kehan Li | UC-1, UC-2, UC-3, UC-4, UC-10 |
| Claire Xiang | UC-5, UC-6, UC-7, UC-12 |
| Tianle Duan | UC-8, UC-9, UC-11, UC-13, UC-14 |

---

## Entities

### Entity 1

### Entity 2

(Add additional entities as needed.)

---

## API Usage

**API Name:**

**Documentation:** [Link]

**How it is used in the program:**

---

## Design Diagrams

### UML Class Diagram


### Sequence Diagrams

---

## How to Run

[Instructions for running the program.]

---

## Notes

[Any additional project information.]
