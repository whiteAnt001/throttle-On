import { ChevronDown, MapPin } from 'lucide-react-native';
import { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import { regions, type Region } from '@/api/rides';
import { colors, font, fontSize, radius } from '@/theme';

type Props = { value?: Region; onChange: (region?: Region) => void };

export function RegionPicker({ value, onChange }: Props) {
  const [open, setOpen] = useState(false);

  return (
    <View>
      <Pressable
        accessibilityRole="button"
        accessibilityLabel="지역 선택"
        aria-expanded={open}
        onPress={() => setOpen(!open)}
        style={styles.current}>
        <MapPin size={20} color={colors.accent} strokeWidth={1.5} />
        <Text style={styles.currentText}>{value ?? '전체 지역'}</Text>
        <ChevronDown size={18} color={colors.textSub} strokeWidth={1.5} />
      </Pressable>
      {open && (
        <View style={styles.options}>
          {[undefined, ...regions].map((region) => (
            <Pressable
              key={region ?? '전체'}
              accessibilityRole="button"
              aria-selected={region === value}
              onPress={() => {
                onChange(region);
                setOpen(false);
              }}
              style={styles.option}>
              <Text style={[styles.optionText, region === value && styles.selected]}>
                {region ?? '전체'}
              </Text>
            </Pressable>
          ))}
        </View>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  current: {
    flexDirection: 'row',
    alignItems: 'center',
    alignSelf: 'flex-start',
    gap: 6,
    minHeight: 48,
  },
  currentText: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.body },
  options: { flexDirection: 'row', borderRadius: radius, backgroundColor: colors.card },
  option: { flex: 1, minHeight: 48, alignItems: 'center', justifyContent: 'center' },
  optionText: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.body },
  selected: { color: colors.accent, fontFamily: font.medium },
});
