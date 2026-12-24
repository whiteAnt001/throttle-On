import { StyleSheet, Text, View } from 'react-native';

import { criteria, type ReviewSummary } from '@/api/reviews';
import { CommentRow } from '@/components/comment-row';
import { colors, font, fontSize } from '@/theme';

export function ReceivedReviews({ summary }: { summary: ReviewSummary }) {
  if (summary.count === 0) return <Text style={styles.sub}>아직 받은 평가가 없어요.</Text>;

  return (
    <View style={styles.box}>
      <Text style={styles.sub}>받은 평가 {summary.count}개</Text>
      <View style={styles.scores}>
        {criteria.map(({ key, label }) => (
          <View key={key} style={styles.score}>
            <Text style={styles.sub}>{label}</Text>
            <Text style={styles.value}>{summary[key]?.toFixed(1)}</Text>
          </View>
        ))}
      </View>
      {summary.comments.length > 0 && (
        <View>
          {summary.comments.map((comment) => (
            <CommentRow key={comment.id} comment={comment} />
          ))}
        </View>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  box: { gap: 12 },
  scores: { flexDirection: 'row' },
  score: { flex: 1, gap: 4 },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
  value: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.large },
});
