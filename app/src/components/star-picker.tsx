import { Star } from 'lucide-react-native';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import { colors, font, fontSize } from '@/theme';

type Props = { label: string; value: number; onChange: (value: number) => void };

export function StarPicker({ label, value, onChange }: Props) {
  return (
    <View style={styles.row}>
      <Text style={styles.label}>{label}</Text>
      <View style={styles.stars}>
        {[1, 2, 3, 4, 5].map((score) => (
          <Pressable
            key={score}
            accessibilityRole="button"
            accessibilityLabel={`${label} ${score}점`}
            aria-selected={score === value}
            onPress={() => onChange(score)}
            style={styles.star}>
            <Star
              size={26}
              color={colors.accent}
              fill={score <= value ? colors.accent : 'none'}
              strokeWidth={1.5}
            />
          </Pressable>
        ))}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  label: { flexShrink: 1, color: colors.text, fontFamily: font.regular, fontSize: fontSize.small },
  stars: { flexDirection: 'row', marginRight: -11 },
  star: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
});
