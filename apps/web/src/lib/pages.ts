/** Junta todas as páginas, para listas de escolha que não podem omitir opções. */
export async function everyPage<T>(
  load: (page: number) => Promise<{ data: { items: T[]; totalPages: number } }>,
): Promise<T[]> {
  const items: T[] = [];
  for (let page = 0, total = 1; page < total; page++) {
    const { data } = await load(page);
    items.push(...data.items);
    total = data.totalPages;
  }
  return items;
}
