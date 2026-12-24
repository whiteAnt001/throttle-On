import { Link, useFocusEffect } from 'expo-router';
import { Plus, UserRound } from 'lucide-react-native';
import { useCallback, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { getTodayRides, type Kind, type Region, type Ride } from '@/api/rides';
import { FeaturedRide } from '@/components/featured-ride';
import { KindPicker } from '@/components/kind-picker';
import { RegionPicker } from '@/components/region-picker';
import { RideCard } from '@/components/ride-card';
import { colors, font, fontSize, radius } from '@/theme';

export default function HomeScreen() {
  const [rides, setRides] = useState<Ride[]>();
  const [region, setRegion] = useState<Region>();
  const [kind, setKind] = useState<Kind>();
  const [failed, setFailed] = useState(false);

  const load = useCallback(() => {
    setFailed(false);
    getTodayRides()
      .then(setRides)
      .catch(() => {
        setRides(undefined);
        setFailed(true);
      });
  }, []);

  useFocusEffect(load);

  const regionRides = rides?.filter((ride) => !region || ride.region === region);
  const featured = regionRides?.find((ride) => ride.joined < ride.capacity);
  const list = regionRides?.filter((ride) => !kind || ride.kind === kind);

  return (
    <SafeAreaView style={styles.screen}>
      <ScrollView contentContainerStyle={styles.content}>
        <View>
          <RegionPicker value={region} onChange={setRegion} />
          <Link href="/profile" asChild>
            <Pressable accessibilityLabel="내 프로필" style={styles.profile}>
              <UserRound size={22} color={colors.accent} strokeWidth={1.5} />
            </Pressable>
          </Link>
          <Text style={styles.greeting}>오늘은 어디로 가볼까요</Text>
        </View>

        {featured && <FeaturedRide ride={featured} />}

        <KindPicker value={kind} onChange={setKind} />

        <View style={styles.list}>
          <Text style={styles.sectionTitle}>오늘 열린 벙</Text>
          {list?.map((ride) => (
            <RideCard key={ride.id} ride={ride} />
          ))}
          {list?.length === 0 && <Text style={styles.empty}>아직 열린 벙이 없어요.</Text>}
          {failed && (
            <Pressable accessibilityRole="button" onPress={load} style={styles.retry}>
              <Text style={styles.empty}>벙을 불러오지 못했어요.</Text>
              <Text style={styles.retryText}>다시 시도</Text>
            </Pressable>
          )}
        </View>
      </ScrollView>

      <View style={styles.footer}>
        <Link href="/rides/new" asChild>
          <Pressable style={styles.button}>
            <Plus size={22} color={colors.onAccent} strokeWidth={1.5} />
            <Text style={styles.buttonText}>벙 만들기</Text>
          </Pressable>
        </Link>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.background },
  content: {
    width: '100%',
    maxWidth: 600,
    alignSelf: 'center',
    paddingHorizontal: 20,
    paddingTop: 8,
    paddingBottom: 24,
    gap: 20,
  },
  greeting: {
    color: colors.text,
    fontFamily: font.medium,
    fontSize: fontSize.greeting,
    paddingTop: 12,
  },
  list: { gap: 12, paddingTop: 8 },
  sectionTitle: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.large },
  empty: {
    color: colors.textSub,
    fontFamily: font.regular,
    fontSize: fontSize.body,
    paddingVertical: 12,
  },
  profile: {
    position: 'absolute',
    top: 0,
    right: -13,
    width: 48,
    height: 48,
    alignItems: 'center',
    justifyContent: 'center',
  },
  retry: { minHeight: 48, flexDirection: 'row', alignItems: 'center', gap: 12 },
  retryText: { color: colors.accent, fontFamily: font.medium, fontSize: fontSize.body },
  footer: {
    width: '100%',
    maxWidth: 600,
    alignSelf: 'center',
    paddingHorizontal: 20,
    paddingVertical: 12,
  },
  button: {
    minHeight: 56,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    borderRadius: radius,
    backgroundColor: colors.accent,
  },
  buttonText: { color: colors.onAccent, fontFamily: font.medium, fontSize: fontSize.body },
});
