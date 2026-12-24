import { useState } from 'react';
import { Pressable, StyleSheet, Text, TextInput, View } from 'react-native';

import { ApiError, saveError } from '@/api/client';
import { createReview, criteria, type ReviewTarget, type Scores } from '@/api/reviews';
import { CommentRow } from '@/components/comment-row';
import { StarPicker } from '@/components/star-picker';
import { colors, font, fontSize, radius } from '@/theme';

type Props = { rideId: number; target: ReviewTarget };

export function ReviewForm({ rideId, target }: Props) {
  const [scores, setScores] = useState<Scores>({ punctuality: 0, safety: 0, manner: 0 });
  const [comment, setComment] = useState('');
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const [done, setDone] = useState(target.isReviewed);

  const submit = async () => {
    const missing = criteria.find(({ key }) => scores[key] === 0);
    if (missing) return setError(`${missing.label} 별점을 골라주세요.`);

    setError('');
    setSaving(true);
    try {
      await createReview(rideId, {
        revieweeId: target.memberId,
        ...scores,
        comment: comment.trim(),
      });
      setDone(true);
    } catch (e) {
      const conflict = e instanceof ApiError && e.status === 409;
      setError(
        conflict
          ? e.message
          : saveError(e, '평가를 남기지 못했어요. 잠시 후 다시 시도해 주세요.'),
      );
      setSaving(false);
    }
  };

  return (
    <View style={styles.card}>
      <View style={styles.person}>
        <Text style={styles.name}>{target.nickname}</Text>
        <Text style={styles.sub}>{target.bike}</Text>
      </View>
      {done ? (
        <>
          <Text style={styles.sub}>평가를 남겼어요.</Text>
          {target.reviewId !== null && target.comment !== '' && (
            <CommentRow
              comment={{ id: target.reviewId, comment: target.comment, isMine: true }}
            />
          )}
        </>
      ) : (
        <>
          <View>
            {criteria.map(({ key, label }) => (
              <StarPicker
                key={key}
                label={label}
                value={scores[key]}
                onChange={(value) => setScores({ ...scores, [key]: value })}
              />
            ))}
          </View>
          <TextInput
            accessibilityLabel={`${target.nickname} 한줄평`}
            value={comment}
            onChangeText={setComment}
            placeholder="한줄평 (선택)"
            placeholderTextColor={colors.textSub}
            maxLength={50}
            style={styles.input}
          />
          {error !== '' && (
            <Text accessibilityRole="alert" style={styles.error}>
              {error}
            </Text>
          )}
          <Pressable
            accessibilityRole="button"
            disabled={saving}
            onPress={submit}
            style={({ pressed }) => [styles.button, (pressed || saving) && styles.pressed]}>
            <Text style={styles.buttonText}>평가 남기기</Text>
          </Pressable>
        </>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  card: { padding: 20, borderRadius: radius, backgroundColor: colors.card, gap: 12 },
  person: { gap: 4 },
  name: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.large },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
  input: {
    minHeight: 52,
    paddingHorizontal: 16,
    borderRadius: 16,
    backgroundColor: colors.background,
    color: colors.text,
    fontFamily: font.regular,
    fontSize: fontSize.body,
  },
  error: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.small },
  button: {
    minHeight: 52,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: 16,
    backgroundColor: colors.accent,
  },
  buttonText: { color: colors.onAccent, fontFamily: font.medium, fontSize: fontSize.body },
  pressed: { opacity: 0.6 },
});
