export const WIDTH = 530;
export const HEIGHT = 300;
const RADIUS = 10;

/** @param {number} node */
export function name(node) {
  return String.fromCharCode("a".charCodeAt(0) + node);
}

/** @param {CanvasRenderingContext2D} painter @param {import("./protocol").Point} from
 * @param {import("./protocol").Point} to @param {boolean} paired
 * @param {boolean} selected @param {string} color @param {number} weight
 */
function drawArc(painter, from, to, paired, selected, color, weight) {
  const [ax, ay] = from;
  const [bx, by] = to;
  const length = Math.hypot(bx - ax, by - ay);
  const dx = (bx - ax) / length;
  const dy = (by - ay) / length;
  const shift = paired ? 3.5 : 0;
  const x0 = ax + dx * RADIUS - dy * shift;
  const y0 = ay + dy * RADIUS + dx * shift;
  const x1 = bx - dx * RADIUS - dy * shift;
  const y1 = by - dy * RADIUS + dx * shift;
  const tipX = 0.7 * x1 + 0.3 * x0;
  const tipY = 0.7 * y1 + 0.3 * y0;
  painter.strokeStyle = painter.fillStyle = color;
  painter.lineWidth = selected ? 2.8 : 1.4;
  painter.beginPath();
  painter.moveTo(x0, y0);
  painter.lineTo(x1, y1);
  painter.stroke();
  painter.beginPath();
  painter.moveTo(tipX + dx * 5, tipY + dy * 5);
  painter.lineTo(tipX - dx * 3 - dy * 3.5, tipY - dy * 3 + dx * 3.5);
  painter.lineTo(tipX - dx * 3 + dy * 3.5, tipY - dy * 3 - dx * 3.5);
  painter.fill();
  const labelX = tipX - dy * 9;
  const labelY = tipY + dx * 9;
  painter.lineWidth = 3;
  painter.strokeStyle = "#f5f8fb";
  painter.strokeText(String(weight), labelX, labelY);
  painter.fillStyle = "#263d56";
  painter.fillText(String(weight), labelX, labelY);
}

/** @param {HTMLCanvasElement} canvas @param {import("./protocol").Result} state
 * @param {number | null} selected @param {number} activeArc
 */
export function drawNetwork(canvas, state, selected, activeArc) {
  const painter = canvas.getContext("2d");
  if (!painter) throw new Error("Canvas is unavailable.");
  painter.setTransform(canvas.width / WIDTH, 0, 0, canvas.height / HEIGHT, 0, 0);
  painter.fillStyle = "#f5f8fb";
  painter.fillRect(0, 0, WIDTH, HEIGHT);
  painter.font = "600 10px system-ui, sans-serif";
  painter.textAlign = "center";
  painter.textBaseline = "middle";
  const { arcs, nodes, search } = state;
  arcs.forEach(([tail, head, weight], index) => {
    const paired = arcs.some(([a, b]) => a === head && b === tail);
    const color = search?.tree.includes(index) ? "#a64032"
      : search?.parents.includes(index) ? "#6678b8" : "#76899b";
    drawArc(painter, nodes[tail], nodes[head], paired, index === activeArc, color, weight);
  });
  painter.font = "700 12px system-ui, sans-serif";
  nodes.forEach(([x, y], index) => {
    painter.beginPath();
    painter.arc(x, y, RADIUS, 0, 2 * Math.PI);
    painter.fillStyle = search?.finished.includes(index) ? "#fae2dc"
      : index === 0 ? "#b9d9f4" : "#fff";
    painter.fill();
    painter.strokeStyle = selected === index ? "#b86c16" : "#40586e";
    painter.lineWidth = selected === index ? 3 : 1.5;
    painter.stroke();
    painter.fillStyle = "#192e43";
    painter.fillText(name(index), x, y + 0.5);
  });
}
