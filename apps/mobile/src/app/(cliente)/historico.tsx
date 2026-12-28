import { useInfiniteQuery } from "@tanstack/react-query";
import { AppointmentCard } from "@/components/appointment-card";
import { Loaded } from "@/components/feedback";
import { More } from "@/components/more";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { historyQuery } from "@/lib/own-data";

export default function HistoryScreen() {
  const history = useInfiniteQuery(historyQuery);
  return (
    <Screen onRefresh={() => history.refetch()} refreshing={history.isRefetching}>
      <Loaded query={history}>
        {({ pages }) => {
          const appointments = pages.flatMap(({ items }) => items);
          return appointments.length === 0 ? (
            <Text tone="muted">Seus horários passados e cancelados aparecem aqui.</Text>
          ) : (
            appointments.map((appointment) => <AppointmentCard key={appointment.id} appointment={appointment} />)
          );
        }}
      </Loaded>
      <More query={history} />
    </Screen>
  );
}
