import Ionicons from "@expo/vector-icons/Ionicons";
import { Tabs } from "expo-router/js-tabs";
import type { ComponentProps } from "react";
import { View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { fonts } from "@/theme";
import { themedStyles, useTheme } from "./theme-provider";

type Name = ComponentProps<typeof Ionicons>["name"];
/** Só os ícones que existem cheios e em contorno. */
type Icon = { [N in Name]: `${N}-outline` extends Name ? N : never }[Name];

export type Tab = { name: string; title: string; icon: Icon; hidden?: boolean };

/** Cabe o ícone e o nome da aba, sem contar a barra do aparelho. */
const BAR_HEIGHT = 68;

export function TabBar({ tabs }: { tabs: Tab[] }) {
  const styles = useStyles();
  const { colors } = useTheme();
  const insets = useSafeAreaInsets();
  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: colors.primary,
        tabBarInactiveTintColor: colors.muted,
        tabBarLabelStyle: { fontFamily: fonts.medium, fontSize: 12 },
        tabBarStyle: {
          height: BAR_HEIGHT + insets.bottom,
          paddingTop: 6,
          backgroundColor: colors.card,
          borderTopColor: colors.border,
        },
      }}
    >
      {tabs.map(({ name, title, icon, hidden }) => (
        <Tabs.Screen
          key={name}
          name={name}
          options={{
            title,
            href: hidden ? null : undefined,
            // O ícone cheio e o fundo mostram a aba atual sem depender só da cor.
            tabBarIcon: ({ color, focused }) => (
              <View style={[styles.icon, focused && styles.current]}>
                <Ionicons name={focused ? icon : `${icon}-outline`} color={color as string} size={22} />
              </View>
            ),
            tabBarIconStyle: styles.icon,
          }}
        />
      ))}
    </Tabs>
  );
}

const useStyles = themedStyles(({ colors }) => ({
  icon: { width: 56, height: 30, borderRadius: 15, alignItems: "center", justifyContent: "center" },
  current: { backgroundColor: colors.secondary },
}));
