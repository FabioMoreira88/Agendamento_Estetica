import type { UseInfiniteQueryResult } from "@tanstack/react-query";
import { Button } from "./button";
import { FormError } from "./feedback";

export function More({ query }: { query: UseInfiniteQueryResult }) {
  if (!query.hasNextPage) return null;
  return (
    <>
      {query.isFetchNextPageError && <FormError error={query.error} />}
      <Button variant="outline" busy={query.isFetchingNextPage} onPress={() => query.fetchNextPage()}>
        Ver mais
      </Button>
    </>
  );
}
