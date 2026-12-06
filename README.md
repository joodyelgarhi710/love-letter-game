# Love Letter – Multiplayer Card Game in Java

A networked multiplayer version of the card game **Love Letter**, written in Java with a client–server architecture.
Players connect to a central server, chat with each other and play rounds of Love Letter in the terminal.

Built during the Software Development Practical at **LMU Munich** (winter semester 2024/25).

---

## Features

- **Client–server architecture** with Java sockets (TCP, port 9806)
- **Multithreaded server** – every connected player is handled by their own thread (`PlayerHandler`)
- **2–4 players** per game; the game starts automatically once enough players have joined
- **Unique player names**, join/leave notifications and clean disconnect with `bye`
- **Group chat** for all players and **private messages** with `/dm <player> <message>`
- **Full card logic** for all 8 Love Letter cards: Guard, Priest, Baron, Handmaid, Prince, King, Countess and Princess
- **Turn management**, Handmaid protection, player elimination and round end detection
- **Scoring with tokens of affection** – the number of tokens needed to win depends on the number of players
- Thread-safe shared game state (`synchronized` blocks) and Javadoc documentation

## Project structure

```
src/
  GameServer.java      # starts the server and accepts player connections
  PlayerHandler.java   # one thread per player: chat, commands, turns, card effects, scoring
  PlayerClient.java    # terminal client: sends input, listens for server messages
  DeckManager.java     # the card deck: shuffling, drawing, card values
practice/
  Probe*.java          # early practice programs (one-way client/server chat), not part of the game
pom.xml                # Maven build configuration
```

## How to run

Requires Java 8 or newer.

```bash
# compile
javac -d out src/*.java

# 1) start the server
java -cp out GameServer

# 2) start one client per player (in separate terminals)
java -cp out PlayerClient
```

Each player enters a name. As soon as at least two players have joined, the game starts.

| Command | What it does |
|---|---|
| `/play` | play a card when it's your turn |
| `/dm <player> <message>` | send a private message |
| any other text | chat with all players |
| `bye` | leave the game |

## What I learned

- Designing a client–server application with sockets and streams
- Handling several players at once with threads and keeping shared state consistent with synchronisation
- Turning the rules of a real card game into game logic, including edge cases (e.g. protected players, eliminations, last player standing)
- Debugging concurrency problems step by step and documenting progress with Git

## Tech stack

Java · Sockets · Multithreading · Maven · Git · IntelliJ IDEA

## Author

**Joody Elgarhi** – [LinkedIn](https://www.linkedin.com/in/joody-elgarhi-41424431a) · [GitHub](https://github.com/joodyelgarhi710)

*Love Letter is a card game by Seiji Kanai. This is a student project for learning purposes.*
