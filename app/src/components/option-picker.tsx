import { Pressable, StyleSheet, Text, View } from 'react-native';

import { colors, font, fontSize, radius } from '@/theme';

type Props<T extends string> = {
  options: readonly T[];
  value?: T;
  onChange: (value: T) => void;
};

export function OptionPicker<T extends string>({ options, value, onChange }: Props<T>) {
  return (
    <View style={styles.options}>
      {options.map((option) => {
        const selected = option === value;
        return (
          <Pressable
            key={option}
            accessibilityRole="button"
            aria-selected={selected}
            onPress={() => onChange(option)}
            style={[styles.option, selected && styles.selected]}>
            <Text style={[styles.text, selected && styles.textSelected]}>{option}</Text>
          </Pressable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  options: { flexDirection: 'row', gap: 10 },
  option: {
    flex: 1,
    minHeight: 52,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: radius,
    backgroundColor: colors.card,
  },
  selected: { backgroundColor: colors.accent },
  text: { color: colors.text, fontFamily: font.regular, fontSize: fontSize.body },
  textSelected: { color: colors.onAccent },
});
