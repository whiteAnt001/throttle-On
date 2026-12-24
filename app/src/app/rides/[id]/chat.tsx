import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import { Fragment, useCallback, useRef, useState } from 'react';
import {
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  type ScrollViewInstance,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { SafeAreaView, useSafeAreaInsets } from 'react-native-safe-area-context';

import { loginStep } from '@/api/auth';
import { getMessages, sendMessage, watchMessages, type ChatMessage } from '@/api/chat';
import { ApiError, saveError } from '@/api/client';
import { formatDate } from '@/api/rides';
import { MessageRow } from '@/components/message-row';
import { colors, font, fontSize, radius } from '@/theme';

const HEADER_HEIGHT = Platform.OS === 'ios' ? 44 : 56;

export default function ChatScreen() {
  const router = useRouter();
  const insets = useSafeAreaInsets();
  const { id } = useLocalSearchParams<{ id: string }>();
  const rideId = Number(id);
  const [messages, setMessages] = useState<ChatMessage[]>();
  const [closed, setClosed] = useState('');
  const [text, setText] = useState('');
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);
  const scroll = useRef<ScrollViewInstance>(null);
  const shownId = useRef(0);

  const load = useCallback(
    () =>
      getMessages(rideId)
        .then((loaded) => {
          setMessages(loaded);
          setError('');
        })
        .catch((e) => {
          const step = loginStep(e, `/rides/${rideId}/chat`);
          if (step) return router.replace(step);
          // 빠졌거나 대화가 닫혔으면 서버가 알려준 이유만 보여준다.
          const refused = e instanceof ApiError && (e.status === 409 || e.status === 404);
          if (refused) setClosed(e.message);
          else setError('대화를 불러오지 못했어요. 연결되면 다시 불러올게요.');
        }),
    [rideId, router],
  );

  useFocusEffect(
    useCallback(() => {
      setClosed('');
      load();
      return watchMessages(rideId, load);
    }, [load, rideId]),
  );

  const send = async () => {
    const trimmed = text.trim();
    if (!trimmed || sending) return;

    setError('');
    setSending(true);
    try {
      await sendMessage(rideId, trimmed);
      setText('');
      await load();
    } catch (e) {
      const step = loginStep(e, `/rides/${rideId}/chat`);
      if (step) return router.replace(step);
      if (e instanceof ApiError && e.status === 409) setClosed(e.message);
      else setError(saveError(e, '보내지 못했어요. 잠시 후 다시 시도해 주세요.'));
    } finally {
      setSending(false);
    }
  };

  // 지난 대화를 읽는 중에 밀리지 않도록 새 메시지가 왔을 때만 맨 아래로 내린다.
  const scrollToNew = () => {
    const lastId = messages?.at(-1)?.id ?? 0;
    if (lastId <= shownId.current) return;
    shownId.current = lastId;
    scroll.current?.scrollToEnd({ animated: false });
  };

  if (closed !== '') return <Text style={styles.closed}>{closed}</Text>;

  return (
    <SafeAreaView style={styles.screen} edges={['bottom']}>
      <KeyboardAvoidingView
        behavior={Platform.OS === 'web' ? undefined : 'padding'}
        keyboardVerticalOffset={insets.top + HEADER_HEIGHT}
        style={styles.body}>
        <ScrollView
          ref={scroll}
          onContentSizeChange={scrollToNew}
          keyboardShouldPersistTaps="handled"
          style={styles.body}
          contentContainerStyle={styles.content}>
          <Text style={styles.sub}>
            참여한 사람끼리만 볼 수 있고, 출발하고 하루가 지나면 닫혀요.
          </Text>
          {messages?.map((message, i) => (
            <Fragment key={message.id}>
              {message.sentDate !== messages[i - 1]?.sentDate && (
                <Text style={styles.date}>{formatDate(message.sentDate)}</Text>
              )}
              <MessageRow message={message} />
            </Fragment>
          ))}
        </ScrollView>
        <View style={styles.footer}>
          {error !== '' && (
            <Text accessibilityRole="alert" style={styles.error}>
              {error}
            </Text>
          )}
          <View style={styles.inputRow}>
            <TextInput
              accessibilityLabel="메시지"
              value={text}
              onChangeText={setText}
              onSubmitEditing={send}
              submitBehavior="submit"
              returnKeyType="send"
              placeholder="메시지를 적어주세요"
              placeholderTextColor={colors.textSub}
              maxLength={300}
              style={styles.input}
            />
            <Pressable
              accessibilityRole="button"
              disabled={sending}
              onPress={send}
              style={({ pressed }) => [styles.button, (pressed || sending) && styles.pressed]}>
              <Text style={styles.buttonText}>보내기</Text>
            </Pressable>
          </View>
        </View>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.background },
  body: { flex: 1 },
  content: {
    width: '100%',
    maxWidth: 600,
    alignSelf: 'center',
    paddingHorizontal: 20,
    paddingBottom: 16,
    gap: 14,
  },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
  date: {
    color: colors.textSub,
    fontFamily: font.regular,
    fontSize: fontSize.small,
    textAlign: 'center',
    paddingTop: 8,
  },
  footer: {
    width: '100%',
    maxWidth: 600,
    alignSelf: 'center',
    paddingHorizontal: 20,
    paddingVertical: 12,
    gap: 10,
  },
  error: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.small },
  inputRow: { flexDirection: 'row', gap: 8 },
  input: {
    flex: 1,
    minWidth: 0,
    minHeight: 52,
    paddingHorizontal: 18,
    borderRadius: radius,
    backgroundColor: colors.card,
    color: colors.text,
    fontFamily: font.regular,
    fontSize: fontSize.body,
  },
  button: {
    minHeight: 52,
    paddingHorizontal: 18,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: radius,
    backgroundColor: colors.accent,
  },
  buttonText: { color: colors.onAccent, fontFamily: font.medium, fontSize: fontSize.body },
  pressed: { opacity: 0.6 },
  closed: {
    color: colors.textSub,
    fontFamily: font.regular,
    fontSize: fontSize.body,
    padding: 20,
  },
});
