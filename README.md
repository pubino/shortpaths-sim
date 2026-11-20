# Shortest Paths Simulator

[Run in your browser](https://pubino.github.io/shortpaths-sim/).

Build a directed graph on the canvas or generate a seeded network. Set
individual arc times or randomize them, then initialize Dijkstra and choose
**Step Dijkstra** to finalize one more node. The original Java implementation
follows incoming arcs, so the result is the travel time from each node toward
node `a`. It only finalizes tentative distances strictly below the sum of
all arc times. Nodes at this limit are marked unresolved.

Browser travel times are whole numbers from 0 to 1,000,000. The editor
supports 19 nodes, 100 arcs, and up to 10 incoming arcs per node. Use the same
seed on a fresh page to repeat the Java random sequence.

Preview with `docker-compose up --build preview` on http://localhost:8000.
Run the Java comparison, Python checks, and Chromium tests with
`docker-compose run --build --rm test`. Run the JavaScript checks with
`docker-compose run --build --rm js-check`.


Part of [Prof. Robert Vanderbei's Java Applications](https://pubino.github.io/vanderbei-apps#shortpaths-sim).

An interactive Java application for visualizing Dijkstra's shortest path algorithm. Originally developed by Robert Vanderbei, Princeton University (1997).

## Overview

This educational tool allows users to:
- Build custom network graphs with nodes and directed arcs
- Assign travel times (weights) to arcs
- Run Dijkstra's algorithm step-by-step
- Visualize the shortest path tree as it grows

## Features

- **Build Network Mode**: Create nodes by clicking, connect them by clicking and dragging
- **Edit Travel Times Mode**: Click on arcs to modify their travel times
- **Setup Dijkstra**: Initialize the algorithm with destination node 'a'
- **Do Dijkstra**: Execute one step of the algorithm (process the nearest unfinished node)
- **Random Problem Generator**: Create random network topologies for practice
- **Undo**: Revert the last action

## Requirements

- Java 14+ (for running the JAR)
- Java 14+ with `jpackage` (for building macOS app bundle)

## Building

```bash
# Build the JAR file
make jar

# Build macOS .app bundle (unsigned)
make app
```

## Running

```bash
# Run the JAR
make run

# Or run directly
java -jar dist/ShortPathsSim.jar
```

## Usage

### Building a Network
1. Select "Build Network" mode from the dropdown
2. Click on the canvas to create node 'a' (the destination)
3. Click on an existing node, then click elsewhere to create a connected node
4. Hold Shift while clicking to create one-way arcs

### Setting Travel Times
1. Select "Edit Travel Times" mode
2. Click on an arc to edit its travel time
3. Enter the new value and click "Set Time"

### Running Dijkstra's Algorithm
1. Click "Setup Dijkstra" to initialize the algorithm
   - Node 'a' becomes the source (finished, shown in red)
   - Initial path lengths are computed for nodes with arcs into 'a'
2. Click "Do Dijkstra" repeatedly to process nodes
   - Each click finds the unfinished node with smallest path length
   - That node is marked finished (red)
   - Incoming arcs are checked for shorter paths to 'a'
   - The tree arc is highlighted

### Visual Indicators
- **Gray nodes**: Unfinished nodes
- **Red nodes**: Finished nodes (shortest path found)
- **Gray arcs**: Non-tree arcs
- **Red arcs**: Tree arcs (part of shortest path tree)
- **Yellow numbers**: Current path length estimates

## Project Structure

```
shortpaths-sim/
├── network/
│   └── shortpaths/
│       └── ShortPaths.java    # Main app, Node, Arc, NetFrame, NetCanvas, etc.
├── myutil/
│   └── AppletFrame.java       # Applet-to-Frame wrapper
├── Makefile                   # Build configuration
└── .github/workflows/         # CI/CD configuration
```

## Algorithm

This demonstration runs Dijkstra backwards along directed arcs to find paths to node 'a'.

1. Set the distance of 'a' to 0 and all others to the sum of the arc times. Use the direct arc times for nodes with arcs into 'a'
2. Mark 'a' as finished
3. Repeat while an unfinished node has a distance strictly below the sum of the arc times:
   - Find unfinished node with minimum distance
   - Mark it as finished
   - Update distances to unfinished nodes with arcs into this node
   - If a shorter path is found, update the parent pointer

The algorithm maintains a shortest path tree, shown in red in the visualization.
