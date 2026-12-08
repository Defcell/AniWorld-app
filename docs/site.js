"use strict";

const filterGroup = document.querySelector("[data-filters]");
const cards = [...document.querySelectorAll(".app-card[data-kind]")];
const count = document.querySelector("[data-result-count]");

if (filterGroup && cards.length) {
  filterGroup.hidden = false;
  const buttons = [...filterGroup.querySelectorAll("[data-filter]")];
  for (const button of buttons) {
    button.addEventListener("click", () => {
      const filter = button.dataset.filter;
      let visible = 0;
      for (const card of cards) {
        card.hidden = filter !== "all" && card.dataset.kind !== filter;
        if (!card.hidden) visible++;
      }
      for (const other of buttons) {
        other.setAttribute("aria-pressed", String(other === button));
      }
      if (count) count.textContent = `${visible} ${visible === 1 ? "Ausgabe" : "Ausgaben"}`;
    });
  }
}

if ("IntersectionObserver" in window && window.matchMedia("(prefers-reduced-motion: no-preference)").matches) {
  const observer = new IntersectionObserver(entries => {
    for (const entry of entries) {
      if (entry.isIntersecting) {
        entry.target.classList.add("in-view");
        observer.unobserve(entry.target);
      }
    }
  }, { threshold: 0.1 });
  for (const section of document.querySelectorAll(".reveal")) observer.observe(section);
}
