"use strict";
// Het openingsdiagram vat verbindingen samen. Alle 64 activaties zijn afzonderlijk zichtbaar.
function diagram() {
  const { x, a, k } = forward(weights[500], 15);
  const green = "#00675e",
    ink = "#132d31",
    red = "#b64022";
  let svg = "";
  function line(x1, y1, x2, y2, active) {
    svg += `<path d="M${x1} ${y1} C${x1 + 50} ${y1},${x2 - 50} ${y2},${x2} ${y2}" fill="none" stroke="${active ? green : ink}" opacity="${active ? 0.4 : 0.09}"/>`;
  }
  function text(x, y, value, color = ink, size = 13) {
    svg += `<text x="${x}" y="${y}" fill="${color}" font-family="monospace" font-size="${size}" font-weight="bold" text-anchor="middle">${value}</text>`;
  }
  text(43, 26, "10 BITS");
  text(222, 26, "64 NEURONEN");
  text(414, 26, "4 KLASSEN");
  x.forEach((v, i) => {
    const y = 61 + i * 31;
    for (let j = 0; j < 8; j++) line(58, y, 155, 100 + j * 27, v && j === i - 5);
    svg += `<circle cx="43" cy="${y}" r="13" fill="${v ? green : "#e2e8e1"}"/>`;
    text(43, y + 5, v, v ? "white" : ink, 15);
  });
  labels.forEach((name, i) => {
    const y = 95 + i * 70;
    for (let j = 0; j < 8; j++) line(290, 100 + j * 27, 360, y, i === k);
    svg += `<rect x="360" y="${y - 20}" width="106" height="40" rx="8" fill="${i === k ? red : "#e2e8e1"}"/>`;
    text(413, y + 5, name, i === k ? "white" : ink, 15);
  });
  a.forEach((v, i) => {
    svg += `<rect x="${148 + (i % 8) * 19}" y="${92 + Math.floor(i / 8) * 27}" width="16" height="17" rx="3" fill="${v ? green : "#d7e1d9"}" opacity="${v ? 0.42 + (0.58 * v) / Math.max(...a) : 1}"/>`;
  });
  text(221, 344, "ReLU > 0", green);
  text(221, 363, a.filter((v) => v > 0).length + " actief", green);
  $("network").innerHTML = svg;
}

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

function explainModel() {
  const m = weights[500],
    x = bits(15);
  $("sampleRow").innerHTML = x
    .map(
      (bit, i) =>
        `<div class="${bit ? "included" : ""}"><b>${bit}</b>×<span>${fmt(m.w1[6][i], 3)}</span></div>`,
    )
    .join("");
  const versions = Object.entries(weights);
  $("epochs").innerHTML = versions
    .map(([epoch, model]) => {
      let train = 0,
        test = 0;
      for (let n = 1; n <= 1023; n++) {
        if (forward(model, n).k !== expected(n)) continue;
        if (n <= 100) test++;
        else train++;
      }
      const bar = (v, group) =>
        `<div class="history ${group}"><div class="track"><i style="width:${v}%"></i></div><b>${fmt(v, 1)}%</b></div>`;
      return `<div class="pair"><b>Ronde ${epoch}</b><div>${bar((train / 923) * 100, "train")}${bar(test, "test")}</div></div>`;
    })
    .join("");
}
explainModel();

let previous;
function trainingChart(f) {
  const before = previous || f;
  const bars = f.p
    .map(
      (p, i) => `<div class="distribution ${i === 3 ? "goal" : ""}">
  <b>${labels[i]}</b><div class="track"><i style="width:${100 * p}%"></i><span style="left:${100 * before.p[i]}%"></span></div>
  <span>${fmt(100 * p, 2)}%</span></div>`,
    )
    .join("");
  $("progress105").innerHTML =
    `<strong>Stap ${count} · voorspelling ${display(105, f.k)} · doel FizzBuzz</strong>
  ${bars}<div class="loss">Loss ${previous ? fmt(-Math.log(before.p[3]), 4) + " → " : ""}${fmt(-Math.log(f.p[3]), 4)}</div>
  <div class="connections">
   <div>Laatste bit → neuron ${neuron}<b>${previous ? fmt(previous.inputWeight, 5) + " → " : ""}${fmt(demo.w1[neuron][9], 5)}</b></div>
   <div>Neuron ${neuron} → FizzBuzz<b>${previous ? fmt(previous.outputWeight, 5) + " → " : ""}${fmt(demo.w2[3][neuron], 5)}</b></div>
  </div>`;
}

let demo, count;
const initial = forward(weights[0], 105);
const neuron = winner(initial.a.map((v, i) => Math.abs(v * weights[0].w2[3][i])));
function update(commit) {
  const f = forward(demo, 105),
    h = neuron;
  const error = f.p.slice();
  error[3] -= 1;
  const slope = f.a.map((v, i) => (v > 0 ? sum(error.map((d, k) => d * demo.w2[k][i])) : 0));
  const w = demo.w2[3][h],
    grad = error[3] * f.a[h],
    first = demo.w1[h][9];
  if (commit) {
    previous = { ...f, inputWeight: first, outputWeight: w };
    demo.w1.forEach((row, i) => {
      row.forEach((v, j) => (row[j] -= 0.05 * slope[i] * f.x[j]));
      demo.b1[i] -= 0.05 * slope[i];
    });
    demo.w2.forEach((row, k) => {
      row.forEach((v, j) => (row[j] -= 0.05 * error[k] * f.a[j]));
      demo.b2[k] -= 0.05 * error[k];
    });
    count++;
    update(false);
    return;
  }
  trainingChart(f);
  $("step").innerHTML =
    `<p><b>Stap ${count} · P(FizzBuzz) ${fmt(f.p[3] * 100, 3)}% · loss ${fmt(-Math.log(f.p[3]), 5)}</b></p>
    <p>Voor FizzBuzz is het doel 1, voor de andere drie klassen 0. De fout per uitgang is kans min doel.</p>
    <div class="math">Fouten [${error.map((v) => fmt(v)).join("  ")}]</div>
    <p><b>Uitvoergewicht W₂[3, ${h}]</b> · Vermenigvuldig de fout voor FizzBuzz met de activatie van neuron ${h}. Zo bereken je de helling voor dit gewicht.</p>
    <div class="math">${fmt(error[3])} × ${fmt(f.a[h])} = ${fmt(grad)}\nVolgende waarde ≈ ${fmt(w)} − 0,05 × (${fmt(grad)}) = ${fmt(w - 0.05 * grad)}</div>
    <p><b>Invoergewicht W₁[${h}, 9]</b> · Tel de vier fouten op, elk vermenigvuldigd met het oude gewicht van neuron ${h} naar die uitgang. Bij een inactief neuron wordt de helling nul. Vermenigvuldig met het laatste bit van 105, hier een 1.</p>
    <div class="math">Helling = ${fmt(slope[h])} × 1\nVolgende waarde ≈ ${fmt(first)} − 0,05 × (${fmt(slope[h])}) = ${fmt(first - 0.05 * slope[h])}</div>
    <p>Een bias volgt dezelfde regel met invoer 1. Klik om alle updates tegelijk door te voeren.</p>`;
}
function reset() {
  demo = structuredClone(weights[0]);
  previous = null;
  count = 0;
  update(false);
}
$("learn").onclick = () => update(true);
$("reset").onclick = reset;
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
for (let n = 1; n <= 100; n++) {
  const b = document.createElement("button"),
    k = forward(weights[500], n).k;
  b.dataset.n = n;
  b.textContent = n;
  b.title = `${n} → ${display(n, k)} · verwacht ${display(n, expected(n))}`;
  b.setAttribute("aria-label", b.title);
  if (k !== expected(n)) b.className = "miss";
  $("testgrid").append(b);
}
document.querySelectorAll("[data-n]").forEach(
  (b) =>
    (b.onclick = () => {
      $("number").value = b.dataset.n;
      if (b.parentElement.id === "testgrid") {
        $("epoch").value = 500;
        $("model").scrollIntoView();
      }
      render(true);
    }),
);
document
  .querySelectorAll("[data-file]")
  .forEach(
    (a) =>
      (a.href =
        "https://github.com/robbertvdzon/fizzbuzz-ai/blob/main/src/main/kotlin/nl/robbertvdzon/fizzbuzz/" +
        a.dataset.file +
        ".kt"),
  );
diagram();
reset();
render(true);
