# Shortest Paths Simulator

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
- **Setup Dijkstra**: Initialize the algorithm from node 'a'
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
2. Click on the canvas to create node 'a' (the source)
3. Click on an existing node, then click elsewhere to create a connected node
4. Hold Shift while clicking to create one-way arcs

### Setting Travel Times
1. Select "Edit Travel Times" mode
2. Click on an arc to edit its travel time
3. Enter the new value and click "Set Time"

### Running Dijkstra's Algorithm
1. Click "Setup Dijkstra" to initialize the algorithm
   - Node 'a' becomes the source (finished, shown in red)
   - Initial path lengths are computed for neighbors
2. Click "Do Dijkstra" repeatedly to process nodes
   - Each click finds the unfinished node with smallest path length
   - That node is marked finished (red)
   - Its neighbors' path lengths are updated if a shorter path is found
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

Dijkstra's algorithm finds shortest paths from a source node to all other nodes:

1. Initialize: Set source distance to 0, all others to infinity
2. Mark source as finished
3. Repeat until all nodes finished:
   - Find unfinished node with minimum distance
   - Mark it as finished
   - Update distances to its unfinished neighbors
   - If a shorter path is found, update the parent pointer

The algorithm maintains a shortest path tree, shown in red in the visualization.
