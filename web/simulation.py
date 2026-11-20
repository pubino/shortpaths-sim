"""Directed network editing and NetCanvas's reverse-arc Dijkstra steps."""

import json
from copy import copy
from math import cos, pi, sin, sqrt
from typing import TypedDict

WIDTH, HEIGHT = 530, 300
MAX_NODES, MAX_ARCS, MAX_INCOMING = 19, 100, 10
MAX_TIME = 1_000_000
EPS = 1e-4
Point = tuple[int, int]
Arc = tuple[int, int, int]


class SearchState(TypedDict):
    limit: int
    distances: list[int]
    parents: list[int | None]
    finished: list[int]
    tree: list[int]
    done: bool


class Snapshot(TypedDict):
    nodes: list[Point]
    arcs: list[Arc]
    search: SearchState | None
    undo: bool


class JavaRandom:
    def __init__(self, seed: int) -> None:
        self.state = (seed ^ 0x5DEECE66D) & ((1 << 48) - 1)

    def bits(self, width: int) -> int:
        self.state = (self.state * 0x5DEECE66D + 11) & ((1 << 48) - 1)
        return self.state >> (48 - width)

    def random(self) -> float:
        return ((self.bits(26) << 27) + self.bits(27)) / (1 << 53)


def whole(value: object, low: int, high: int, label: str) -> int:
    if low > high:
        raise ValueError(f"Add {label.lower()} entries before selecting one.")
    if type(value) is not int or not low <= value <= high:
        raise ValueError(f"{label} must be a whole number from {low} to {high}.")
    return value


def distance(x: int, y: int) -> float:
    return sqrt(x * x + y * y)


def planar(start: Point, end: Point, nodes: list[Point], arcs: list[Arc]) -> bool:
    x0, y0 = start
    x1, y1 = end
    a21, a22 = y0 - y1, x1 - x0
    for tail, head, _ in arcs:
        tx, ty = nodes[tail]
        hx, hy = nodes[head]
        a11, a12 = ty - hy, hx - tx
        b1, b2 = x1 - hx, y1 - hy
        determinant = a11 * a22 - a21 * a12
        if abs(determinant) < 1e-6:
            return False
        s = (a11 * b1 + a12 * b2) / determinant
        t = (a21 * b1 + a22 * b2) / determinant
        if EPS < s < 1 - EPS and EPS < t < 1 - EPS:
            return False
    return True


def grazing(start: Point, end: Point, nodes: list[Point]) -> bool:
    x0, y0 = start
    x1, y1 = end
    for x, y in nodes:
        ax, ay, bx, by = x0 - x, y0 - y, x1 - x, y1 - y
        left, right = distance(ax, ay), distance(bx, by)
        if left >= EPS and right >= EPS and (ax * bx + ay * by) / (left * right) < -0.8:
            return True
    return False


def links(tail: int, head: int, both: bool) -> list[Arc]:
    return ([(tail, head, 0)] if both else []) + [(head, tail, 0)]


def random_topology(
    size: int, root: Point, rng: JavaRandom
) -> tuple[list[Point], list[Arc]]:
    nodes = [root]
    arcs: list[Arc] = []
    radius = (WIDTH + HEIGHT) / 8.0
    for i in range(1, size):
        for _ in range(20_000):
            parent = int(i * rng.random())
            x0, y0 = nodes[parent]
            angle = 2 * pi * rng.random()
            x, y = int(x0 + radius * cos(angle)), int(y0 + radius * sin(angle))
            if not (
                0.1 * WIDTH <= x < 0.9 * WIDTH and 0.1 * HEIGHT <= y < 0.9 * HEIGHT
            ):
                continue
            if any(distance(a - x, b - y) < radius / 2 for a, b in nodes):
                continue
            point = (x, y)
            if planar(nodes[parent], point, nodes, arcs) and not grazing(
                nodes[parent], point, nodes
            ):
                nodes.append(point)
                arcs.extend(links(parent, i, rng.random() < 0.5))
                break
        else:
            raise ValueError(
                "The layout ran out of room. Try another seed or fewer nodes."
            )
    for i, start in enumerate(nodes):
        for j in range(i + 1, size):
            end = nodes[j]
            if planar(start, end, nodes, arcs) and not grazing(start, end, nodes):
                arcs.extend(links(i, j, rng.random() < 0.5)[: MAX_ARCS - len(arcs)])
    return nodes, arcs


class Search:
    def __init__(self, size: int, arcs: list[Arc]) -> None:
        self.limit = sum(arc[2] for arc in arcs)
        self.distances = [0] + [self.limit] * (size - 1)
        self.parents: list[int | None] = [None] * size
        self.finished = [0]
        self.tree: list[int] = []
        self.incoming: list[list[tuple[int, int, int]]] = [[] for _ in range(size)]
        for index, (tail, head, time) in enumerate(arcs):
            self.incoming[head].append((index, tail, time))
        for index, tail, time in self.incoming[0]:
            self.distances[tail] = time
            self.parents[tail] = index

    def next_node(self) -> int | None:
        best, candidate = self.limit, None
        for node, path_length in enumerate(self.distances):
            if node not in self.finished and path_length < best:
                best, candidate = path_length, node
        return candidate

    def step(self) -> None:
        node = self.next_node()
        if node is None:
            return
        self.finished.append(node)
        for index, tail, time in self.incoming[node]:
            path_length = self.distances[node] + time
            if tail not in self.finished and path_length < self.distances[tail]:
                self.distances[tail] = path_length
                self.parents[tail] = index
        parent = self.parents[node]
        if parent is not None:
            self.tree.append(parent)

    def snapshot(self) -> SearchState:
        return {
            "limit": self.limit,
            "distances": self.distances.copy(),
            "parents": self.parents.copy(),
            "finished": self.finished.copy(),
            "tree": self.tree.copy(),
            "done": self.next_node() is None,
        }


class Network:
    def __init__(self) -> None:
        self.nodes: list[Point] = [(25, 150)]
        self.arcs: list[Arc] = []
        self.history: list[tuple[list[Point], list[Arc]]] = []
        self.search: Search | None = None
        self.seed: int | None = None
        self.rng = JavaRandom(0)

    def replace(self, nodes: list[Point], arcs: list[Arc]) -> None:
        if len(nodes) > MAX_NODES or len(arcs) > MAX_ARCS:
            raise ValueError("Use at most 19 nodes and 100 arcs.")
        incoming = [0] * len(nodes)
        for _, head, _ in arcs:
            incoming[head] += 1
        if any(count > MAX_INCOMING for count in incoming):
            raise ValueError("A node can accept at most 10 incoming arcs.")
        if (nodes, arcs) != (self.nodes, self.arcs):
            self.history.append((self.nodes, self.arcs))
            self.history = self.history[-100:]
            self.nodes, self.arcs = nodes, arcs
            self.search = None

    def apply(self, parameters: str) -> Snapshot:
        request = json.loads(parameters)
        if not isinstance(request, dict):
            raise ValueError("Choose a network operation.")
        match request.get("action"):
            case "status":
                pass
            case "setup":
                self.search = Search(len(self.nodes), self.arcs)
            case "step":
                if self.search is None:
                    raise ValueError("Set up Dijkstra before taking a step.")
                self.search.step()
            case "undo":
                if self.history:
                    self.nodes, self.arcs = self.history.pop()
                    self.search = None
            case "reset":
                self.replace([(25, 150)], [])
                self.search = None
            case "zero":
                self.replace(
                    self.nodes, [(tail, head, 0) for tail, head, _ in self.arcs]
                )
                self.search = None
            case "generate" | "weights":
                seed = whole(request.get("seed"), -(2**31), 2**31 - 1, "Seed")
                rng = copy(self.rng) if self.seed == seed else JavaRandom(seed)
                if request["action"] == "generate":
                    size = whole(request.get("size"), 1, MAX_NODES, "Nodes")
                    nodes, arcs = random_topology(size, self.nodes[0], rng)
                    self.replace(nodes, arcs)
                else:
                    arcs = []
                    for tail, head, _ in self.arcs:
                        dx = self.nodes[head][0] - self.nodes[tail][0]
                        dy = self.nodes[head][1] - self.nodes[tail][1]
                        time = int((5 * rng.random() + 3) * distance(dx, dy) / 50)
                        arcs.append((tail, head, time))
                    self.replace(self.nodes, arcs)
                self.seed, self.rng = seed, rng
                self.search = None
            case "node" | "move" | "link" | "time":
                self.edit(request)
            case _:
                raise ValueError("Choose a network operation.")
        return {
            "nodes": self.nodes,
            "arcs": self.arcs,
            "search": self.search.snapshot() if self.search is not None else None,
            "undo": bool(self.history),
        }

    def edit(self, request: dict[str, object]) -> None:
        action = request["action"]
        nodes, arcs = self.nodes.copy(), self.arcs.copy()
        last_node = len(nodes) - 1
        if action in ("node", "move"):
            x = whole(request.get("x"), 12, WIDTH - 12, "Horizontal position")
            y = whole(request.get("y"), 12, HEIGHT - 12, "Vertical position")
            index = (
                whole(request.get("node"), 0, last_node, "Node")
                if action == "move"
                else len(nodes)
            )
            if any(
                i != index and distance(a - x, b - y) < 22
                for i, (a, b) in enumerate(nodes)
            ):
                raise ValueError("Leave at least 22 units between nodes.")
            if action == "move":
                nodes[index] = (x, y)
            else:
                nodes.append((x, y))
                if "connect" in request:
                    other = whole(request["connect"], 0, last_node, "First node")
                    arcs.extend(links(other, index, request.get("both") is True))
        elif action == "link":
            tail = whole(request.get("tail"), 0, last_node, "First node")
            head = whole(request.get("head"), 0, last_node, "Second node")
            if tail == head:
                raise ValueError("Select two different nodes.")
            if any({a, b} == {tail, head} for a, b, _ in arcs):
                raise ValueError("These nodes already share a link.")
            arcs.extend(
                links(tail, head, True)
                if request.get("both") is True
                else [(tail, head, 0)]
            )
        else:
            index = whole(request.get("arc"), 0, len(arcs) - 1, "Arc")
            time = whole(request.get("time"), 0, MAX_TIME, "Travel time")
            tail, head, _ = arcs[index]
            arcs[index] = (tail, head, time)
        self.replace(nodes, arcs)
