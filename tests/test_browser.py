import threading
import unittest
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

from playwright.sync_api import (
    Browser,
    BrowserContext,
    Page,
    Playwright,
    expect,
    sync_playwright,
)

BUILD = Path(__file__).resolve().parents[1] / "build"


class BrowserTest(unittest.TestCase):
    server: ThreadingHTTPServer
    thread: threading.Thread
    playwright: Playwright
    browser: Browser
    context: BrowserContext
    page: Page

    @classmethod
    def setUpClass(cls) -> None:
        if not (BUILD / "site/index.html").is_file():
            raise RuntimeError("Build the site before running browser tests.")
        # Serve from a subdirectory to match a GitHub project Pages URL.
        cls.server = ThreadingHTTPServer(
            ("127.0.0.1", 0), partial(SimpleHTTPRequestHandler, directory=BUILD)
        )
        cls.thread = threading.Thread(target=cls.server.serve_forever, daemon=True)
        cls.thread.start()
        cls.addClassCleanup(cls.server.server_close)
        cls.addClassCleanup(cls.thread.join, 5)
        cls.addClassCleanup(cls.server.shutdown)
        cls.playwright = sync_playwright().start()
        cls.addClassCleanup(cls.playwright.stop)
        cls.browser = cls.playwright.chromium.launch()
        cls.addClassCleanup(cls.browser.close)

    def setUp(self) -> None:
        self.context = self.browser.new_context()
        self.addCleanup(self.context.close)
        self.page = self.context.new_page()
        self.base_url = f"http://127.0.0.1:{self.server.server_port}/site/"

    def test_editor_and_directed_search(self) -> None:
        self.page.goto(self.base_url)
        setup = self.page.get_by_role("button", name="Setup Dijkstra")
        expect(setup).to_be_enabled(timeout=45_000)
        graph = self.page.locator("#graph")
        box = graph.bounding_box()
        assert box is not None

        def click(x: float, y: float) -> None:
            graph.click(
                position={"x": x * box["width"] / 530, "y": y * box["height"] / 300}
            )

        click(25, 150)
        expect(self.page.get_by_role("status")).to_contain_text("Selected node a")
        click(130, 140)
        expect(self.page.get_by_role("status")).to_have_text("Node added.")
        arc = self.page.get_by_label("Arc", exact=True)
        expect(arc).to_contain_text("a → b")
        expect(arc).to_contain_text("b → a")
        time = self.page.get_by_label("Travel time", exact=True)
        set_time = self.page.get_by_role("button", name="Set time", exact=True)
        for edge, value in (("a → b", "9"), ("b → a", "4")):
            arc.select_option(label=edge)
            time.fill(value)
            set_time.click()
            expect(self.page.get_by_role("status")).to_have_text("Travel time updated.")

        setup.click()
        node_b = self.page.get_by_role("row").filter(
            has=self.page.get_by_role("rowheader", name="b", exact=True)
        )
        expect(node_b).to_contain_text("4")
        expect(node_b).to_contain_text("Tentative")
        step = self.page.get_by_role("button", name="Step Dijkstra")
        step.click()
        expect(node_b).to_contain_text("Final")
        expect(step).to_be_disabled()
        self.page.get_by_role("button", name="Undo edit").click()
        expect(self.page.get_by_role("heading", name="Distances to a")).to_be_hidden()
        expect(time).to_have_value("0")

    def test_seeded_network_and_mobile_layout(self) -> None:
        self.page.goto(self.base_url)
        generate = self.page.get_by_role("button", name="Generate network")
        expect(generate).to_be_enabled(timeout=45_000)
        self.page.get_by_label("Seed").fill("42")
        generate.click()
        expect(self.page.get_by_role("status")).to_have_text("Network generated.")
        self.page.get_by_role("button", name="Randomize times").click()
        expect(self.page.get_by_role("status")).to_have_text("Travel times randomized.")
        self.page.get_by_role("button", name="Setup Dijkstra").click()
        expect(self.page.get_by_role("rowheader", name="g", exact=True)).to_be_visible()
        self.page.set_viewport_size({"width": 390, "height": 844})
        self.assertTrue(
            self.page.evaluate("document.documentElement.scrollWidth <= innerWidth")
        )

    def test_runtime_failure_shows_retry(self) -> None:
        self.page.route("**/vendor/pyodide.js", lambda route: route.abort())
        self.page.goto(self.base_url)
        expect(self.page.get_by_role("alert")).to_contain_text("Python could not load")
        expect(self.page.get_by_role("button", name="Reload")).to_be_visible()
