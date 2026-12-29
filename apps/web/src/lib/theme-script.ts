export const STORAGE_KEY = "tema";
export const DARK_CLASS = "dark";

/** Roda antes de a página aparecer, para o fundo claro não piscar para quem escolheu o escuro. */
export const THEME_SCRIPT = `try{if(localStorage.getItem("${STORAGE_KEY}")==="escuro")document.documentElement.classList.add("${DARK_CLASS}")}catch{}`;
