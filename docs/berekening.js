"use strict";
function heat(name, matrix, h, k, bit) {
  const c = $(name),
    ctx = c.getContext("2d");
  const w = c.width / matrix[0].length,
    height = c.height / matrix.length;
  const max = Math.max(...matrix.flat().map(Math.abs));
  ctx.clearRect(0, 0, c.width, c.height);
  matrix.forEach((row, i) =>
    row.forEach((v, j) => {
      ctx.fillStyle = v < 0 ? "#c74424" : "#00675e";
      ctx.globalAlpha = 0.09 + (0.91 * Math.abs(v)) / max;
      ctx.fillRect(j * w, i * height, w - 1, height - 1);
    }),
  );
  ctx.globalAlpha = 1;
  ctx.strokeStyle = "#102029";
  ctx.lineWidth = 3;
  if (name === "one") ctx.strokeRect(1, h * height + 1, c.width - 2, height - 2);
  else ctx.strokeRect(h * w + 1, 1, w - 2, c.height - 2);
  ctx.strokeStyle = "#ff9a00";
  ctx.lineWidth = 4;
  ctx.strokeRect(
    (name === "one" ? bit : h) * w + 2,
    (name === "one" ? h : k) * height + 2,
    w - 4,
    height - 4,
  );
}
function numeric(matrix, bias, row, col) {
  const header = matrix[0].map((_, i) => `<th>${i}</th>`).join("");
  const rows = matrix.map((values, i) => {
    const cells = values.map((v, j) => {
      const style = i === row && j === col ? "focus" : i === row || j === col ? "chosen" : "";
      return `<td class="${style}">${fmt(v)}</td>`;
    });
    return `<tr><th>${i}</th>${cells.join("")}<td>${fmt(bias[i])}</td></tr>`;
  });
  return `<div class="scroll" tabindex="0"><table><thead><tr><th>↓ / →</th>${header}<th>bias</th></tr></thead><tbody>${rows.join("")}</tbody></table></div>`;
}
let bit = 9;
function render(auto = false) {
  const n = Number($("number").value);
  const valid = Number.isInteger(n) && n >= 1 && n <= 1023;
  $("validation").textContent = valid ? "" : "Kies een geheel getal van 1 t/m 1023.";
  $("calc").hidden = !valid;
  if (!valid) return;
  const m = weights[$("epoch").value],
    f = forward(m, n);
  const { x, z, a, s, e, p, k } = f;
  if (auto) {
    $("neuron").value = winner(a.map((v, i) => Math.abs(v * m.w2[k][i])));
    $("out").value = k;
  }
  const h = Number($("neuron").value),
    o = Number($("out").value);
  $("bits").innerHTML = x
    .map((v, i) => `<span class="${v ? "on" : ""}">${2 ** (9 - i)}<b>${v}</b></span>`)
    .join("");
  $("binary").textContent = x.flatMap((v, i) => (v ? [2 ** (9 - i)] : [])).join(" + ") + " = " + n;
  $("matrices").innerHTML =
    "<b>W₁</b>" + numeric(m.w1, m.b1, h, bit) + "<b>W₂</b>" + numeric(m.w2, m.b2, o, h);
  heat("one", m.w1, h, o, bit);
  heat("two", m.w2, h, o, bit);
  $("cell").textContent =
    `W₁[${h}, ${bit}] = ${fmt(m.w1[h][bit])} · W₂[${o}, ${h}] = ${fmt(m.w2[o][h])}`;
  $("dot").innerHTML = x
    .map(
      (v, i) =>
        `<div class="${v ? "on" : ""}">${v} × ${fmt(m.w1[h][i])} = ${fmt(v * m.w1[h][i])}</div>`,
    )
    .join("");
  $("relu").textContent =
    `Neuron ${h} · ${fmt(dot(m.w1[h], x))} + (${fmt(m.b1[h])}) = ${fmt(z[h])} → ReLU = ${fmt(a[h])}`;
  const terms = a.map((v, i) => v * m.w2[o][i]);
  $("terms").innerHTML = terms
    .map(
      (v, i) =>
        `<div class="${i === h ? "on" : ""}">h${i} · ${fmt(a[i], 3)} × ${fmt(m.w2[o][i], 3)} = ${fmt(v, 3)}</div>`,
    )
    .join("");
  $("sum").textContent =
    `${labels[o]} · neuron ${h} draagt ${fmt(a[h])} × ${fmt(m.w2[o][h])} = ${fmt(terms[h])} bij.\nSom van 64 bijdragen + bias = ${fmt(sum(terms))} + (${fmt(m.b2[o])}) = ${fmt(s[o])}`;
  $("bars").innerHTML = p
    .map(
      (v, i) =>
        `<div><b>${labels[i]}</b><span>${fmt(s[i], 2)}</span><i style="width:${v * 100}%"></i><span>${v < 0.000001 ? "<0,0001" : fmt(v * 100, 4)}%</span></div>`,
    )
    .join("");
  $("soft").textContent =
    `P(${labels[o]}) = exp(${fmt(s[o])} − (${fmt(s[k])})) / ${fmt(sum(e))} = ${p[o] < 0.000001 ? p[o].toExponential(3) : fmt(p[o], 6)}`;
  $("answer").textContent =
    `${n} → ${labels[k]} → antwoord ${display(n, k)} · verwacht ${display(n, expected(n))} · ${k === expected(n) ? "goed" : "fout"}`;
  $("answer").className = k === expected(n) ? "" : "miss";
}

$("neuron").replaceChildren(...Array.from({ length: 64 }, (_, i) => new Option(i, i)));
$("out").replaceChildren(...labels.map((v, i) => new Option(v, i)));
for (const id of ["one", "two"])
  $(id).onclick = (event) => {
    const rect = $(id).getBoundingClientRect();
    const col = (event.clientX - rect.left) / rect.width,
      row = (event.clientY - rect.top) / rect.height;
    $("neuron").value = Math.floor((id === "one" ? row : col) * 64);
    if (id === "one") bit = Math.floor(col * 10);
    else $("out").value = Math.floor(row * 4);
    render();
  };
for (const id of ["number", "epoch", "neuron", "out"])
  $(id).oninput = () => render(["number", "epoch"].includes(id));
$("strong").onclick = () => render(true);
const requested = Number(new URLSearchParams(location.search).get("n"));
if (Number.isInteger(requested) && requested >= 1 && requested <= 1023) $("number").value = requested;
document.querySelectorAll("[data-n]").forEach(
  (b) =>
    (b.onclick = () => {
      $("number").value = b.dataset.n;
      render(true);
    }),
);
if ($("number").value === "45") {
  $("neuron").value = 6;
  $("out").value = 3;
  render();
} else render(true);
