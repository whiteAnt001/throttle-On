import { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import type { ChatMessage } from '@/api/chat';
import { ReportLink } from '@/components/report-link';
import { colors, font, fontSize, radius } from '@/theme';

/** 다른 사람의 메시지를 누르면 신고할 수 있다. */
export function MessageRow({ message }: { message: ChatMessage }) {
  const [open, setOpen] = useState(false);

  if (message.isMine) {
    return (
      <View style={[styles.row, styles.mine]}>
        <View style={[styles.bubble, styles.myBubble]}>
          <Text style={[styles.text, styles.myText]}>{message.text}</Text>
        </View>
        <Text style={styles.sub}>{message.sentTime}</Text>
      </View>
    );
  }

  return (
    <View style={styles.row}>
      <Text style={styles.sub}>{message.nickname}</Text>
      <Pressable
        accessibilityRole="button"
        accessibilityHint="누르면 신고할 수 있어요"
        onPress={() => setOpen(!open)}
        style={styles.bubble}>
        <Text style={styles.text}>{message.text}</Text>
      </Pressable>
      <Text style={styles.sub}>{message.sentTime}</Text>
      {open && <ReportLink targetType="MESSAGE" targetId={message.id} label="신고" />}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { alignItems: 'flex-start', gap: 4 },
  mine: { alignItems: 'flex-end' },
  bubble: {
    maxWidth: '80%',
    minHeight: 48,
    justifyContent: 'center',
    paddingHorizontal: 16,
    paddingVertical: 12,
    borderRadius: radius,
    backgroundColor: colors.card,
  },
  myBubble: { backgroundColor: colors.accent },
  text: {
    color: colors.text,
    fontFamily: font.regular,
    fontSize: fontSize.body,
    lineHeight: 23,
  },
  myText: { color: colors.onAccent },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
});
