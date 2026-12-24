import { Link } from 'expo-router';
import { Pressable, StyleSheet, Text } from 'react-native';

import type { ReportTarget } from '@/api/reports';
import { colors, font, fontSize } from '@/theme';

type Props = { targetType: ReportTarget; targetId: number; label: string };

export function ReportLink({ targetType, targetId, label }: Props) {
  return (
    <Link href={{ pathname: '/report', params: { targetType, targetId } }} asChild>
      <Pressable style={styles.link}>
        <Text style={styles.text}>{label}</Text>
      </Pressable>
    </Link>
  );
}

const styles = StyleSheet.create({
  link: { minWidth: 48, minHeight: 48, alignItems: 'center', justifyContent: 'center' },
  text: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
});
