import { useFocusEffect } from 'expo-router';
import { useCallback, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import { getBlocks, unblockMember, type Member } from '@/api/members';
import { colors, font, fontSize, radius } from '@/theme';

/** 차단한 사람이 있을 때만 보여준다. */
export function BlockedMembers() {
  const [members, setMembers] = useState<Member[]>([]);
  const [error, setError] = useState('');

  useFocusEffect(
    useCallback(() => {
      setError('');
      getBlocks()
        .then(setMembers)
        .catch(() => setError('차단한 사람을 불러오지 못했어요.'));
    }, []),
  );

  const unblock = (id: number) => {
    setError('');
    unblockMember(id)
      .then(() => setMembers((current) => current.filter((member) => member.id !== id)))
      .catch(() => setError('해제하지 못했어요. 잠시 후 다시 시도해 주세요.'));
  };

  if (members.length === 0 && error === '') return null;

  return (
    <View style={styles.list}>
      <Text style={styles.title}>차단한 사람</Text>
      {error !== '' && <Text style={styles.sub}>{error}</Text>}
      {members.map((member) => (
        <View key={member.id} style={styles.card}>
          <Text style={styles.nickname}>{member.nickname}</Text>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={`${member.nickname} 차단 해제`}
            onPress={() => unblock(member.id)}
            style={styles.action}>
            <Text style={styles.actionText}>해제</Text>
          </Pressable>
        </View>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  list: { gap: 12 },
  title: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.large },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
  card: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingLeft: 18,
    paddingRight: 8,
    paddingVertical: 6,
    borderRadius: radius,
    backgroundColor: colors.card,
  },
  nickname: { flex: 1, color: colors.text, fontFamily: font.medium, fontSize: fontSize.body },
  action: { minWidth: 56, minHeight: 48, alignItems: 'center', justifyContent: 'center' },
  actionText: { color: colors.accent, fontFamily: font.medium, fontSize: fontSize.small },
});
