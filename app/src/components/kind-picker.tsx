import { Pressable, StyleSheet, Text, View } from 'react-native';

import { kinds, type Kind } from '@/api/rides';
import { KindIcon } from '@/components/kind-icon';
import { colors, font, fontSize, radius } from '@/theme';

type Props = { value?: Kind; onChange: (kind?: Kind) => void };

export function KindPicker({ value, onChange }: Props) {
  return (
    <View style={styles.kinds}>
      {kinds.map((item) => {
        const selected = item === value;
        return (
          <Pressable
            key={item}
            accessibilityRole="button"
            aria-selected={selected}
            onPress={() => onChange(selected ? undefined : item)}
            style={[styles.kind, selected && styles.kindSelected]}>
            <KindIcon kind={item} color={selected ? colors.onAccent : colors.accent} />
            <Text style={[styles.kindText, selected && styles.kindTextSelected]}>{item}</Text>
          </Pressable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  kinds: { flexDirection: 'row', gap: 10 },
  kind: {
    flex: 1,
    minHeight: 84,
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    borderRadius: radius,
    backgroundColor: colors.card,
  },
  kindSelected: { backgroundColor: colors.accent },
  kindText: { color: colors.text, fontFamily: font.regular, fontSize: fontSize.small },
  kindTextSelected: { color: colors.onAccent },
});
