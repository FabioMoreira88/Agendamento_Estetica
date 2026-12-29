/*
 * Máscaras para digitar e para mostrar. A mesma função serve aos dois casos, porque formata também o que ainda está pela
 * metade. O separador só aparece quando vem um número depois dele, para a tecla de apagar não ficar presa.
 */

const onlyDigits = (text: string) => text.replace(/\D/g, "");

/** Põe os caracteres nos lugares marcados com # no desenho. */
function fill(pattern: string, characters: string): string {
  let result = "";
  let next = 0;
  for (const symbol of pattern) {
    if (next === characters.length) break;
    result += symbol === "#" ? characters[next++] : symbol;
  }
  return result;
}

/** Como (11) 98765-4321. Também entende 0800, os números curtos de empresas e os de outros países, que começam com +. */
export function maskPhone(text: string): string {
  let digits = onlyDigits(text);
  const typed = text.trimStart();
  if (typed.startsWith("+")) {
    if (!digits.startsWith("55") || digits.length === 2) return `+${digits.slice(0, 15)}`;
    digits = digits.slice(2);
  } else if (digits.startsWith("55") && digits.length > 11 && !typed.startsWith("(")) {
    // Colado com o código do Brasil. Quem digita um número a mais já tem o parêntese da máscara no começo.
    digits = digits.slice(2);
  }
  if (digits.startsWith("0")) return fill("#### ### ####", digits);
  // Nenhum DDD termina em zero: são números como 4004-1234 e 3003-1234.
  if (/^[34]00/.test(digits)) return fill("####-####", digits);
  return fill(digits.length > 10 ? "(##) #####-####" : "(##) ####-####", digits);
}

export const maskCpf = (text: string) => fill("###.###.###-##", onlyDigits(text));

/** CPF até 11 números e CNPJ a partir daí. O CNPJ novo também tem letras, menos nos dois últimos lugares. */
export function maskDocument(text: string): string {
  const characters = text.replace(/[^0-9A-Za-z]/g, "").toUpperCase();
  const cpf = characters.length <= 11 && !/[A-Z]/.test(characters);
  return fill(cpf ? "###.###.###-##" : "##.###.###/####-##", characters);
}

export const maskPostalCode = (text: string) => fill("#####-###", onlyDigits(text));

/** Onde deixar o cursor depois da máscara: logo após o mesmo número em que ele estava. */
export function caretAfterMask(typed: string, caret: number, masked: string): number {
  if (caret >= typed.length) return masked.length;
  const significant = /[0-9A-Za-z+]/;
  let left = [...typed.slice(0, caret)].filter((symbol) => significant.test(symbol)).length;
  let position = 0;
  while (left > 0 && position < masked.length) {
    if (significant.test(masked[position]!)) left--;
    position++;
  }
  return position;
}
