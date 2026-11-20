import json
import subprocess
import tempfile
import unittest
from pathlib import Path

from web.simulation import Network

ROOT = Path(__file__).resolve().parents[1]


class NetworkTest(unittest.TestCase):
    def test_matches_java_topology_weights_and_every_pivot(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            subprocess.run(
                [
                    "javac",
                    "--release",
                    "25",
                    "-d",
                    directory,
                    ROOT / "network/shortpaths/ShortPaths.java",
                    ROOT / "tests/ShortestPathsReference.java",
                ],
                check=True,
                timeout=30,
            )
            cases = [(None, None), ("sentinel", None), (0, 7), (42, 9), (-1, 12)]
            for seed, size in cases:
                with self.subTest(seed=seed, size=size):
                    network = Network()
                    if type(seed) is int:
                        reference_args = ["random", str(seed), str(size)]
                        network.apply(
                            json.dumps(
                                {"action": "generate", "size": size, "seed": seed}
                            )
                        )
                        network.apply(json.dumps({"action": "weights", "seed": seed}))
                    else:
                        reference_args = ["sentinel" if seed else "manual"]
                        for index in range(1, 5):
                            network.apply(
                                json.dumps(
                                    {"action": "node", "x": 50 + 40 * index, "y": 90}
                                )
                            )
                        arcs = (
                            [(1, 0, 4), (2, 1, 0)]
                            if seed
                            else [
                                (1, 0, 3),
                                (2, 0, 3),
                                (3, 1, 5),
                                (3, 2, 2),
                                (4, 3, 1),
                                (0, 4, 99),
                            ]
                        )
                        for arc, (tail, head, weight) in enumerate(arcs):
                            network.apply(
                                json.dumps(
                                    {
                                        "action": "link",
                                        "tail": tail,
                                        "head": head,
                                        "both": False,
                                    }
                                )
                            )
                            network.apply(
                                json.dumps(
                                    {"action": "time", "arc": arc, "time": weight}
                                )
                            )
                    expected = subprocess.check_output(
                        [
                            "java",
                            "-Djava.awt.headless=true",
                            "-cp",
                            directory,
                            "network.shortpaths.ShortestPathsReference",
                            *reference_args,
                        ],
                        text=True,
                        timeout=30,
                    ).splitlines()
                    state = network.apply('{"action":"setup"}')
                    for i in range(0, len(expected), 2):
                        search = state["search"]
                        assert search is not None
                        actual_nodes = [
                            (
                                x,
                                y,
                                search["distances"][node],
                                int(node in search["finished"]),
                                search["parents"][node]
                                if search["parents"][node] is not None
                                else -1,
                            )
                            for node, (x, y) in enumerate(state["nodes"])
                        ]
                        actual_arcs = [
                            (tail, head, time, int(arc in search["tree"]))
                            for arc, (tail, head, time) in enumerate(state["arcs"])
                        ]
                        self.assertEqual(actual_nodes, self.rows(expected[i]))
                        self.assertEqual(actual_arcs, self.rows(expected[i + 1]))
                        state = network.apply('{"action":"step"}')

    @staticmethod
    def rows(line: str) -> list[tuple[int, ...]]:
        return [tuple(map(int, row.split(","))) for row in line.split(";") if row]

    def test_invalid_edit_and_undo_leave_topology_consistent(self) -> None:
        network = Network()
        network.apply('{"action":"node","x":125,"y":150,"connect":0,"both":true}')
        state = network.apply('{"action":"time","arc":0,"time":4}')
        self.assertEqual(state["arcs"], [(0, 1, 4), (1, 0, 0)])
        for invalid in (
            '{"action":"time","arc":0,"time":-1}',
            '{"action":"link","tail":0,"head":1,"both":true}',
            '{"action":"node","x":125,"y":150,"connect":0,"both":true}',
        ):
            with self.assertRaises(ValueError):
                network.apply(invalid)
        state = network.apply('{"action":"undo"}')
        self.assertEqual(state["arcs"], [(0, 1, 0), (1, 0, 0)])
        state = network.apply('{"action":"undo"}')
        self.assertEqual(state["nodes"], [(25, 150)])
        self.assertEqual(state["arcs"], [])

    def test_reset_clears_search_even_when_topology_is_unchanged(self) -> None:
        network = Network()
        for action in ('{"action":"reset"}', '{"action":"zero"}'):
            self.assertIsNotNone(network.apply('{"action":"setup"}')["search"])
            self.assertIsNone(network.apply(action)["search"])
