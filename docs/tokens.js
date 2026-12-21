"use strict";

// Vastgelegd met Qwen/Qwen3-0.6B, zonder chattemplate of extra tokens.
const examples = [
  {
    ids: [1912, 44256, 1147, 275, 1179, 409, 6073, 13],
    note: "‘zit’ bestaat uit twee tokens, ␣z en it. De punt krijgt ook een eigen ID. De spatie vóór ‘bank’ hoort bij token 6073.",
  },
  {
    ids: [1912, 44256, 1147, 275, 1179, 409, 11208, 3667, 17033, 13],
    note: "‘vensterbank’ wordt ␣ven, ster en bank. Voor ‘bank’ staat nu geen spatie. Daarom krijg je ID 17033 in plaats van 6073.",
  },
  {
    ids: [55262, 357, 371, 41919, 1179, 409, 6073, 13],
    note: "Ook hier heeft ␣bank nummer 6073. De tokenizer maakt geen onderscheid tussen een bank om op te zitten en een bank waar je geld stort.",
  },
];
const pieces = {
  13: ".", 275: "it", 357: "␣st", 371: "ort", 409: "␣de", 1147: "␣z",
  1179: "␣op", 1912: "De", 3667: "ster", 6073: "␣bank", 11208: "␣ven",
  17033: "bank", 41919: "␣geld", 44256: "␣kat", 55262: "Ik",
};
const choices = document.querySelectorAll("#choices button");
function showSentence(index) {
  const { ids, note } = examples[index];
  choices.forEach((button, i) => button.setAttribute("aria-pressed", String(i === index)));
  document.getElementById("pieces").innerHTML = ids.map(id =>
    `<span><b>${pieces[id]}</b>ID ${id}</span>`).join("");
  document.getElementById("dimensions").textContent =
    `${ids.length} tokens → ${ids.length} vectoren van elk 1.024 getallen`;
  document.getElementById("observation").textContent = note;
}
choices.forEach((button, i) => button.addEventListener("click", () => showSentence(i)));
showSentence(0);
