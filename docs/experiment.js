"use strict";

// Plot measured counts, including the untrained model at index zero.
(() => {
  const plot = $("experiment-plot");
  const slider = $("round-slider");
  const last = ablation.curves[0].testHits.length - 1;
  slider.max = slider.value = last;
  const colors = ["#295694", "#9d4418", "#7046a0", "#00675e"];
  const names = ["A · Alleen matrices", "B · Alleen bias", "C · Alleen ReLU", "D · Bias en ReLU"];
  let training = false;
  let focus = -1;
  const buttons = names.map((name, i) => {
    const button = document.createElement("button");
    button.style.setProperty("--tone", colors[i]);
    button.innerHTML = name + "<strong></strong>";
    button.onclick = () => {
      focus = focus === i ? -1 : i;
      draw();
    };
    $("series-key").append(button);
    return button;
  });

  function draw() {
    const width = Math.max(265, plot.clientWidth);
    const height = Math.min(350, Math.max(210, width * 0.32));
    const x = round => 48 + (width - 72) * round / last;
    const y = percent => 16 + height * (1 - percent / 100);
    const round = Number(slider.value);
    const total = training ? ablation.trainingSize : ablation.testSize;
    const metric = training ? "trainingHits" : "testHits";
    $("test-view").setAttribute("aria-pressed", !training);
    $("train-view").setAttribute("aria-pressed", training);
    $("round-label").textContent = round;
    plot.setAttribute("viewBox", `0 0 ${width} ${height + 58}`);
    const markup = [];
    for (const tick of [0, 25, 50, 75, 100]) {
      markup.push(`<path d="M48 ${y(tick)}H${x(last)}" stroke="#bccbc6" stroke-dasharray="3 4"/>
        <text x="40" y="${y(tick)+4}" text-anchor="end">${tick}%</text>`);
    }
    const divisions = width < 500 ? 4 : 10;
    for (let i = 0; i <= divisions; i++) {
      const tick = i * last / divisions;
      markup.push(`<text x="${x(tick)}" y="${height + 40}" text-anchor="middle">${tick}</text>`);
    }
    markup.push(`<path d="M${x(round)} 10V${y(0)}" stroke="#233d3b"/>`);
    ablation.curves.forEach((curve, i) => {
      const percent = curve[metric].map(count => count * 100 / total);
      const points = percent.map((value, epoch) => x(epoch).toFixed(2) + "," + y(value).toFixed(2)).join(" ");
      const muted = focus !== -1 && focus !== i;
      buttons[i].setAttribute("aria-pressed", focus === i);
      buttons[i].querySelector("strong").textContent = fmt(percent[round], training ? 2 : 0) + "%";
      markup.push(`<g opacity="${muted ? 0.12 : 1}">
        <polyline stroke="${colors[i]}" stroke-width="${focus === i ? 3 : 1.8}" fill="none"
          stroke-linejoin="round" points="${points}"/>
        <circle cx="${x(round)}" cy="${y(percent[round])}" r="4" fill="${colors[i]}"/>
      </g>`);
    });
    plot.innerHTML = markup.join("");
  }

  $("test-view").onclick = () => { training = false; draw(); };
  $("train-view").onclick = () => { training = true; draw(); };
  slider.oninput = draw;
  draw();
  window.addEventListener("resize", draw);
})();
