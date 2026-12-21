"use strict";
const words = document.getElementById("words");
function tokenize() {
  const output = document.getElementById("tokens");
  output.replaceChildren();
  const tokens = words.value.trim().toLowerCase().split(/\s+/).filter(Boolean);
  for (const word of tokens) {
    const id = ["tik", "tak"].indexOf(word);
    const line = document.createElement("div");
    line.textContent =
      word + " → " + (id < 0 ? "onbekend" : "ID " + id + " → " + ["[1,0  0,5]", "[0,5  1,0]"][id]);
    output.append(line);
  }
  if (!tokens.length) output.textContent = "Typ tik of tak.";
}
words.oninput = tokenize;
tokenize();
