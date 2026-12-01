const API = window.FLOR_API_URL || "http://localhost:8800/api";
const menuToggle = document.querySelector(".menu-toggle");
const nav = document.querySelector(".nav");
const searchButton = document.querySelector(".search-button");
const searchPanel = document.querySelector(".search-panel");
const searchInput = document.querySelector("#search-input");
const searchForm = document.querySelector("#search-form");
const closeSearch = document.querySelector(".close-search");

menuToggle?.addEventListener("click", () => {
  const isOpen = nav?.classList.toggle("open") || false;
  menuToggle.setAttribute("aria-expanded", String(isOpen));
  menuToggle.setAttribute("aria-label", isOpen ? "Fechar menu" : "Abrir menu");
});

nav?.addEventListener("click", (event) => {
  if (event.target.closest("a")) {
    nav.classList.remove("open");
    menuToggle?.setAttribute("aria-expanded", "false");
  }
});

searchButton?.addEventListener("click", () => {
  const isOpen = searchPanel?.classList.toggle("open") || false;
  searchPanel?.setAttribute("aria-hidden", String(!isOpen));
  searchButton.setAttribute("aria-expanded", String(isOpen));
  if (isOpen) searchInput?.focus();
});

closeSearch?.addEventListener("click", () => {
  searchPanel?.classList.remove("open");
  searchPanel?.setAttribute("aria-hidden", "true");
  searchButton?.setAttribute("aria-expanded", "false");
  searchButton?.focus();
});

searchForm?.addEventListener("submit", (event) => {
  event.preventDefault();
  const query = searchInput?.value.trim();
  if (!query) return searchInput?.focus();
  window.location.href = `./loja.html?q=${encodeURIComponent(query)}#catalogo`;
});

function updateCartCount() {
  let quantity = 0;
  try {
    const cart = JSON.parse(localStorage.getItem("flor-cart") || "[]");
    quantity = Array.isArray(cart) ? cart.reduce((sum, item) => sum + (Number(item.quantidade) || 0), 0) : 0;
  } catch {
    quantity = 0;
  }
  document.querySelectorAll(".cart-count").forEach((badge) => {
    badge.textContent = quantity > 99 ? "99+" : String(quantity);
    badge.setAttribute("aria-label", `${quantity} ${quantity === 1 ? "item" : "itens"} no carrinho`);
  });
}

function loadCategoryImages(products) {
  const preferredTypes = {
    BUQUE: ["BUQUE", "ARRANJO", "PLANTA"],
    PLANTA: ["PLANTA", "ARRANJO", "BUQUE"],
    ARRANJO: ["ARRANJO", "BUQUE", "PLANTA"],
  };

  document.querySelectorAll("[data-category]").forEach((card) => {
    const types = preferredTypes[card.dataset.category] || [];
    const product = types.map((type) => products.find((item) => item.tipo === type && item.imagem)).find(Boolean);
    if (!product?.imagem) return;

    const art = card.querySelector(".category-art");
    if (!art) return;
    const image = document.createElement("img");
    image.className = "category-photo";
    image.src = product.imagem;
    image.alt = "";
    image.loading = "lazy";
    image.addEventListener("error", () => {
      art.classList.remove("has-image");
      image.remove();
    }, { once: true });
    art.classList.add("has-image");
    art.prepend(image);
  });
}

updateCartCount();
window.addEventListener("storage", (event) => {
  if (event.key === "flor-cart") updateCartCount();
});

document.addEventListener("keydown", (event) => {
  if (event.key !== "Escape") return;
  searchPanel?.classList.remove("open");
  searchPanel?.setAttribute("aria-hidden", "true");
  searchButton?.setAttribute("aria-expanded", "false");
  nav?.classList.remove("open");
  menuToggle?.setAttribute("aria-expanded", "false");
});

fetch(`${API}/catalog`)
  .then((response) => {
    if (!response.ok) throw new Error(`Catálogo indisponível (${response.status})`);
    return response.json();
  })
  .then(loadCategoryImages)
  .catch(() => {
    // Mantém a arte original das categorias quando a API estiver indisponível.
  });
