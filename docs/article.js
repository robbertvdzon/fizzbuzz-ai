"use strict";
document
  .querySelectorAll("[data-file]")
  .forEach(
    (a) =>
      (a.href =
        "https://github.com/robbertvdzon/fizzbuzz-ai/blob/main/src/main/kotlin/nl/robbertvdzon/fizzbuzz/" +
        a.dataset.file +
        ".kt"),
  );
if (document.getElementById("network")) {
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

  function explainModel() {
    const m = weights[500],
      x = bits(15);
    $("sampleRow").innerHTML = x
      .map(
        (bit, i) =>
          `<div class="${bit ? "included" : ""}"><b>${bit}</b>×<span>${fmt(m.w1[6][i], 3)}</span></div>`,
      )
      .join("");
  }
  diagram();
  explainModel();
}
