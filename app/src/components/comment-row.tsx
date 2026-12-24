import { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import { deleteComment, type ReviewComment } from '@/api/reviews';
import { ReportLink } from '@/components/report-link';
import { colors, font, fontSize } from '@/theme';

/** 내가 쓴 한줄평은 지울 수 있고, 다른 사람이 쓴 것은 신고할 수 있다. */
export function CommentRow({ comment }: { comment: ReviewComment }) {
  const [confirming, setConfirming] = useState(false);
  const [deleted, setDeleted] = useState(false);
  const [failed, setFailed] = useState(false);

  const remove = () => {
    setFailed(false);
    deleteComment(comment.id)
      .then(() => setDeleted(true))
      .catch(() => setFailed(true));
  };

  if (deleted) return <Text style={styles.sub}>한줄평을 지웠어요.</Text>;

  return (
    <View>
      <View style={styles.row}>
        <Text style={styles.comment}>{comment.comment}</Text>
        {!comment.isMine && (
          <ReportLink targetType="REVIEW" targetId={comment.id} label="신고" />
        )}
        {comment.isMine && !confirming && (
          <Pressable
            accessibilityRole="button"
            onPress={() => setConfirming(true)}
            style={styles.action}>
            <Text style={styles.sub}>지우기</Text>
          </Pressable>
        )}
      </View>
      {confirming && (
        <View style={styles.row}>
          <Text style={styles.comment}>한줄평을 지울까요?</Text>
          <Pressable
            accessibilityRole="button"
            onPress={() => setConfirming(false)}
            style={styles.action}>
            <Text style={styles.sub}>돌아가기</Text>
          </Pressable>
          <Pressable accessibilityRole="button" onPress={remove} style={styles.action}>
            <Text style={styles.confirm}>지울게요</Text>
          </Pressable>
        </View>
      )}
      {failed && (
        <Text accessibilityRole="alert" style={styles.sub}>
          지우지 못했어요. 잠시 후 다시 시도해 주세요.
        </Text>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { minHeight: 48, flexDirection: 'row', alignItems: 'center', gap: 12 },
  comment: { flex: 1, color: colors.text, fontFamily: font.regular, fontSize: fontSize.small },
  action: { minWidth: 48, minHeight: 48, alignItems: 'center', justifyContent: 'center' },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
  confirm: { color: colors.accent, fontFamily: font.medium, fontSize: fontSize.small },
});
