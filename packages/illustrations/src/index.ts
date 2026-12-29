export type Illustration = "care" | "money" | "results" | "team" | "admin";

/** Desenhos próprios, em 200 × 120. Usam uma cor só, em várias transparências, sobre a cor do cartão. */
const ART: Record<Illustration, (color: string, card: string) => string> = {
  // Calendário com um dia marcado e um ramo de flores.
  care: (color, card) => `
      <rect x="52" y="26" width="82" height="76" rx="10" fill="${card}" />
      <path d="M52 36a10 10 0 0 1 10-10h62a10 10 0 0 1 10 10v12H52z" opacity="0.85" />
      <path d="M72 18v14M114 18v14" stroke="${color}" stroke-width="5" stroke-linecap="round" />
      <g opacity="0.25">
        <rect x="62" y="57" width="12" height="10" rx="3" />
        <rect x="80" y="57" width="12" height="10" rx="3" />
        <rect x="98" y="57" width="12" height="10" rx="3" />
        <rect x="116" y="57" width="10" height="10" rx="3" />
        <rect x="62" y="73" width="12" height="10" rx="3" />
        <rect x="62" y="89" width="12" height="7" rx="3" />
        <rect x="80" y="89" width="12" height="7" rx="3" />
      </g>
      <path d="M94 93c-9-6-13-10-13-15a6.5 6.5 0 0 1 13-2 6.5 6.5 0 0 1 13 2c0 5-4 9-13 15z" />
      <path d="M148 106c-2-22 0-36 8-50" fill="none" stroke="${color}" stroke-width="3" stroke-linecap="round" opacity="0.6" />
      <path d="M148 88c-12-1-17-7-18-16 11 0 17 6 18 16zM149 78c11 0 18-5 21-14-12-1-19 4-21 14z" opacity="0.5" />
      <g transform="translate(158 44)">
        <g opacity="0.7">
          <ellipse cy="-11" rx="7" ry="10" />
          <ellipse cy="-11" rx="7" ry="10" transform="rotate(72)" />
          <ellipse cy="-11" rx="7" ry="10" transform="rotate(144)" />
          <ellipse cy="-11" rx="7" ry="10" transform="rotate(216)" />
          <ellipse cy="-11" rx="7" ry="10" transform="rotate(288)" />
        </g>
        <circle r="5" fill="${card}" />
      </g>
    `,
  // Carteira com um cartão saindo e moedas empilhadas.
  money: (color, card) => `
      <rect x="62" y="22" width="70" height="44" rx="7" opacity="0.45" transform="rotate(-8 97 44)" />
      <rect x="62" y="33" width="70" height="8" opacity="0.5" transform="rotate(-8 97 44)" />
      <rect x="44" y="44" width="98" height="58" rx="10" fill="${card}" />
      <rect x="44" y="44" width="98" height="58" rx="10" opacity="0.85" />
      <path d="M52 54h82" stroke="${card}" stroke-width="2" stroke-dasharray="5 5" opacity="0.6" />
      <path d="M112 64h32a4 4 0 0 1 4 4v12a4 4 0 0 1-4 4h-32a10 10 0 0 1 0-20z" fill="${card}" />
      <path d="M112 64h32a4 4 0 0 1 4 4v12a4 4 0 0 1-4 4h-32a10 10 0 0 1 0-20z" opacity="0.35" />
      <circle cx="114" cy="74" r="4" fill="${card}" />
      <rect x="154" y="94" width="30" height="8" rx="4" fill="${card}" />
      <rect x="154" y="94" width="30" height="8" rx="4" opacity="0.75" />
      <rect x="154" y="85" width="30" height="8" rx="4" fill="${card}" />
      <rect x="154" y="85" width="30" height="8" rx="4" opacity="0.6" />
      <rect x="154" y="76" width="30" height="8" rx="4" fill="${card}" />
      <rect x="154" y="76" width="30" height="8" rx="4" opacity="0.45" />
      <circle cx="169" cy="56" r="14" fill="${card}" />
      <circle cx="169" cy="56" r="14" opacity="0.6" />
      <circle cx="169" cy="56" r="9" fill="none" stroke="${card}" stroke-width="2" />
    `,
  // Barras subindo, com a linha de crescimento.
  results: (color, card) => `
      <rect x="38" y="20" width="124" height="82" rx="10" fill="${card}" />
      <path d="M52 40h96M52 58h96M52 76h96" stroke="${color}" stroke-width="1.5" opacity="0.18" />
      <rect x="56" y="72" width="14" height="20" rx="4" opacity="0.35" />
      <rect x="78" y="62" width="14" height="30" rx="4" opacity="0.5" />
      <rect x="100" y="66" width="14" height="26" rx="4" opacity="0.65" />
      <rect x="122" y="46" width="14" height="46" rx="4" opacity="0.85" />
      <path
        d="M58 60l27-12 22 6 30-24"
        fill="none"
        stroke="${color}"
        stroke-width="4"
        stroke-linecap="round"
        stroke-linejoin="round"
      />
      <circle cx="138" cy="29" r="6" />
      <circle cx="162" cy="86" r="22" fill="${card}" />
      <circle cx="162" cy="86" r="18" opacity="0.3" />
      <path d="M162 86V68a18 18 0 0 1 15.6 27z" />
    `,
  // Frasco com válvula, pote de creme e folhas.
  team: (color, card) => `
      <path d="M150 100c14-14 20-32 18-52-15 8-23 27-18 52z" opacity="0.35" />
      <path d="M146 100c-1-16 4-30 14-42" fill="none" stroke="${card}" stroke-width="2" />
      <path d="M40 100c-10-12-13-26-10-42 13 8 18 24 10 42z" opacity="0.35" />
      <rect x="56" y="46" width="36" height="56" rx="9" fill="${card}" />
      <rect x="56" y="46" width="36" height="56" rx="9" opacity="0.8" />
      <rect x="62" y="62" width="24" height="24" rx="4" fill="${card}" />
      <path d="M74 67c5 6 7 8 7 11a7 7 0 0 1-14 0c0-3 2-5 7-11z" opacity="0.7" />
      <rect x="67" y="36" width="14" height="10" rx="2" opacity="0.55" />
      <path d="M62 24h20a4 4 0 0 1 4 4v3H76v6h-4v-6H62a3.5 3.5 0 0 1 0-7z" />
      <rect x="102" y="70" width="46" height="32" rx="8" fill="${card}" />
      <rect x="102" y="70" width="46" height="32" rx="8" opacity="0.5" />
      <rect x="99" y="58" width="52" height="14" rx="5" />
      <path d="M112 86h26" stroke="${card}" stroke-width="4" stroke-linecap="round" />
    `,
  // Fachada do estabelecimento, com o toldo.
  admin: (color, card) => `
      <rect x="52" y="44" width="96" height="58" rx="4" fill="${card}" />
      <rect x="52" y="44" width="96" height="58" rx="4" opacity="0.18" />
      <rect x="62" y="66" width="38" height="24" rx="3" opacity="0.45" />
      <path d="M68 84l12-12M78 86l14-14" stroke="${card}" stroke-width="3" stroke-linecap="round" />
      <rect x="112" y="64" width="24" height="38" rx="3" opacity="0.8" />
      <circle cx="130" cy="84" r="2.5" fill="${card}" />
      <path d="M50 28h100l8 20H42z" opacity="0.85" />
      <path d="M65.2 48L70 28h10l-2 20zM88.4 48L90 28h10v20zM111.6 48L110 28h10l3 20zM134.8 48L130 28h10l6 20z" fill="${card}" opacity="0.55" />
      <path d="M42 48h23.200a11.6 9 0 0 1-23.2 0zM65.2 48h23.200a11.6 9 0 0 1-23.2 0zM88.4 48h23.200a11.6 9 0 0 1-23.2 0zM111.6 48h23.200a11.6 9 0 0 1-23.2 0zM134.8 48H158a11.6 9 0 0 1-23.2 0z" />
      <path d="M30 102h140" stroke="${color}" stroke-width="4" stroke-linecap="round" opacity="0.5" />
      <path d="M166 100V84" stroke="${color}" stroke-width="3" opacity="0.6" />
      <circle cx="166" cy="76" r="11" opacity="0.45" />
    `,
};

/** O mesmo desenho serve para a web e para o aplicativo, que só trocam as cores. */
export function illustration(name: Illustration, color: string, card: string): string {
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 120" fill="${color}">${ART[name](color, card)}</svg>`;
}
