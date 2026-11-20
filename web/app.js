import { drawNetwork, HEIGHT, name, WIDTH } from "./view.js";

/**
 * @template {Element} T
 * @param {string} id
 * @param {{new(): T}} constructor
 */
function find(id, constructor) {
  const node = document.getElementById(id);
  if (!(node instanceof constructor)) throw new Error(`Missing element ${id}`);
  return node;
}

const controls = find("controls", HTMLFieldSetElement);
const canvas = find("graph", HTMLCanvasElement);
const generate = find("generate-form", HTMLFormElement);
const size = find("size", HTMLInputElement);
const seed = find("seed", HTMLInputElement);
const weights = find("weights", HTMLButtonElement);
const links = find("link-form", HTMLFormElement);
const tail = find("tail", HTMLSelectElement);
const head = find("head", HTMLSelectElement);
const both = find("both", HTMLInputElement);
const link = find("link", HTMLButtonElement);
const times = find("times", HTMLFormElement);
const arc = find("arc", HTMLSelectElement);
const time = find("time", HTMLInputElement);
const zero = find("zero", HTMLButtonElement);
const setTime = find("set-time", HTMLButtonElement);
const undo = find("undo", HTMLButtonElement);
const clear = find("clear", HTMLButtonElement);
const setup = find("setup", HTMLButtonElement);
const step = find("step", HTMLButtonElement);
const status = find("status", HTMLElement);
const error = find("error", HTMLElement);
const retry = find("retry", HTMLButtonElement);
const results = find("results", HTMLElement);
const distances = find("distances", HTMLTableSectionElement);
const limitNote = find("limit-note", HTMLElement);

const worker = new Worker(new URL("./worker.js", import.meta.url));
/** @type {import("./protocol").Result | null} */
let state = null;
/** @type {number | null} */
let selected = null;
/** @type {{ node: number; pointer: number; x: number; y: number } | null} */
let press = null;
let id = 0;
let message = "";

/** @param {import("./protocol").Operation} operation @param {string} nextMessage */
function send(operation, nextMessage) {
  message = nextMessage;
  controls.disabled = true;
  error.hidden = true;
  worker.postMessage({ id: ++id, parameters: operation });
}

/** @param {HTMLSelectElement} select @param {string[]} options @param {number} fallback */
function restoreOptions(select, options, fallback = 0) {
  const old = select.selectedIndex;
  select.replaceChildren(...options.map((label, index) => new Option(label, String(index))));
  select.selectedIndex = old >= 0 && old < options.length ? old : Math.min(fallback, options.length - 1);
}

function repaint() {
  if (state) drawNetwork(canvas, state, selected, arc.selectedIndex);
}

function showTime() {
  const edge = state?.arcs[arc.selectedIndex];
  time.value = edge ? String(edge[2]) : "";
  repaint();
}

/** @param {import("./protocol").Result} next */
function showResults({ nodes, arcs, search }) {
  results.hidden = !search;
  distances.replaceChildren();
  if (!search) return;
  limitNote.hidden = search.finished.length === nodes.length || !search.done;
  nodes.forEach((_, index) => {
    const row = distances.insertRow();
    const node = document.createElement("th");
    node.scope = "row";
    node.textContent = name(index);
    row.append(node);
    const finalized = search.finished.includes(index);
    const value = search.distances[index];
    const parent = search.parents[index];
    const known = finalized || value < search.limit;
    row.insertCell().textContent = known ? value.toLocaleString() : "—";
    row.insertCell().textContent = known && typeof parent === "number"
      ? name(arcs[parent][1]) : "—";
    row.insertCell().textContent = finalized ? "Final" : known ? "Tentative" : "Unresolved";
  });
}

/** @param {import("./protocol").Result} next */
function refresh(next) {
  state = next;
  selected = null;
  const labels = next.nodes.map((_, index) => name(index));
  restoreOptions(tail, labels);
  restoreOptions(head, labels, 1);
  if (labels.length > 1 && head.selectedIndex === tail.selectedIndex) {
    head.selectedIndex = (tail.selectedIndex + 1) % labels.length;
  }
  restoreOptions(arc, next.arcs.map(([from, to]) => `${name(from)} → ${name(to)}`));
  link.disabled = tail.disabled = head.disabled = labels.length < 2;
  time.disabled = arc.disabled = zero.disabled = setTime.disabled = weights.disabled = !next.arcs.length;
  undo.disabled = !next.undo;
  step.disabled = !next.search || next.search.done;
  showTime();
  showResults(next);
  if (next.search?.done) {
    status.textContent = next.search.finished.length === labels.length
      ? "Every node has a final distance." : "Search stopped with unresolved nodes.";
  } else if (next.search && next.search.finished.length > 1) {
    const node = next.search.finished.at(-1);
    if (node !== undefined) status.textContent = `Finalized node ${name(node)}.`;
  } else {
    status.textContent = message;
  }
}

function randomSeed() {
  if (!seed.value) seed.value = String(crypto.getRandomValues(new Int32Array(1))[0]);
  return seed.valueAsNumber;
}

function showFatal() {
  worker.terminate();
  controls.disabled = true;
  status.textContent = "";
  error.textContent = "Python could not load. Reload to try again.";
  error.hidden = retry.hidden = false;
}

worker.onerror = showFatal;
worker.onmessage = (/** @type {MessageEvent<import("./protocol").Reply>} */ { data }) => {
  if (data.type === "ready") send({ action: "status" }, "Ready to edit the network.");
  if (data.type === "fatal") showFatal();
  if (!("id" in data) || data.id !== id) return;
  controls.disabled = false;
  if (data.type === "error") {
    status.textContent = "";
    error.textContent = data.message;
    error.hidden = false;
    return;
  }
  refresh(data.result);
};

/** @param {PointerEvent} event @returns {import("./protocol").Point} */
function getPosition(event) {
  const rect = canvas.getBoundingClientRect();
  return [
    Math.min(WIDTH - 12, Math.max(12, Math.round(WIDTH * (event.clientX - rect.left) / rect.width))),
    Math.min(HEIGHT - 12, Math.max(12, Math.round(HEIGHT * (event.clientY - rect.top) / rect.height))),
  ];
}

/** @param {number} x @param {number} y */
function nodeAt(x, y) {
  return state?.nodes.findIndex(([a, b]) => Math.hypot(a - x, b - y) <= 13) ?? -1;
}

canvas.addEventListener("pointerdown", (event) => {
  if (!state || controls.disabled || !event.isPrimary || event.button !== 0) return;
  const [x, y] = getPosition(event);
  press = { node: nodeAt(x, y), pointer: event.pointerId, x, y };
  canvas.setPointerCapture(event.pointerId);
});

canvas.addEventListener("pointercancel", () => { press = null; });
canvas.addEventListener("pointerup", (event) => {
  if (!press || event.pointerId !== press.pointer || controls.disabled) return;
  const [x, y] = getPosition(event);
  const from = press;
  press = null;
  if (from.node >= 0 && Math.hypot(from.x - x, from.y - y) > 8) {
    send({ action: "move", node: from.node, x, y }, `Moved node ${name(from.node)}.`);
    return;
  }
  const node = nodeAt(x, y);
  if (node < 0) {
    send(selected === null ? { action: "node", x, y }
      : { action: "node", x, y, connect: selected, both: both.checked && !event.shiftKey },
    "Node added.");
  } else if (selected !== null && selected !== node) {
    send({ action: "link", tail: node, head: selected, both: both.checked && !event.shiftKey },
      "Link added.");
  } else {
    selected = selected === node ? null : node;
    status.textContent = selected === null ? "Ready to edit the network."
      : `Selected node ${name(selected)}. Choose its connection.`;
    repaint();
  }
});

generate.addEventListener("submit", (event) => {
  event.preventDefault();
  if (generate.reportValidity()) {
    send({ action: "generate", size: size.valueAsNumber, seed: randomSeed() }, "Network generated.");
  }
});
weights.addEventListener("click", () => {
  if (seed.reportValidity()) send({ action: "weights", seed: randomSeed() }, "Travel times randomized.");
});
links.addEventListener("submit", (event) => {
  event.preventDefault();
  send({ action: "link", tail: Number(tail.value), head: Number(head.value), both: both.checked },
    "Link added.");
});
times.addEventListener("submit", (event) => {
  event.preventDefault();
  if (times.reportValidity()) {
    send({ action: "time", arc: arc.selectedIndex, time: time.valueAsNumber }, "Travel time updated.");
  }
});
arc.addEventListener("change", showTime);
setup.addEventListener("click", () => send({ action: "setup" }, "Node a finalized."));
step.addEventListener("click", () => send({ action: "step" }, ""));
zero.addEventListener("click", () => send({ action: "zero" }, "Travel times cleared."));
undo.addEventListener("click", () => send({ action: "undo" }, "Edit undone."));
clear.addEventListener("click", () => send({ action: "reset" }, "Network reset."));
retry.addEventListener("click", () => window.location.reload());
