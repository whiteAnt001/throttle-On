import { Link } from 'expo-router';
import { ChevronRight } from 'lucide-react-native';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import { colors, font, fontSize } from '@/theme';

type Props = { id: number; nickname: string; bike: string };

export function MemberRow({ id, nickname, bike }: Props) {
  return (
    <Link href={{ pathname: '/members/[id]', params: { id } }} asChild>
      <Pressable accessibilityLabel={`${nickname} 프로필 보기`} style={styles.row}>
        <View style={styles.text}>
          <Text style={styles.nickname}>{nickname}</Text>
          <Text style={styles.bike}>{bike}</Text>
        </View>
        <ChevronRight size={18} color={colors.accent} strokeWidth={1.5} />
      </Pressable>
    </Link>
  );
}

const styles = StyleSheet.create({
  row: { minHeight: 48, flexDirection: 'row', alignItems: 'center', gap: 12 },
  text: { flex: 1, gap: 4 },
  nickname: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.body },
  bike: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
});
