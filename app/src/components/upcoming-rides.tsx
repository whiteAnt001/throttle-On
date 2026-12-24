import { useFocusEffect } from 'expo-router';
import { useCallback, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';

import { getUpcomingRides, type Ride } from '@/api/rides';
import { RideCard } from '@/components/ride-card';
import { colors, font, fontSize } from '@/theme';

export function UpcomingRides() {
  const [rides, setRides] = useState<Ride[]>();
  const [failed, setFailed] = useState(false);

  useFocusEffect(
    useCallback(() => {
      setFailed(false);
      getUpcomingRides()
        .then(setRides)
        .catch(() => setFailed(true));
    }, []),
  );

  return (
    <View style={styles.list}>
      <Text style={styles.title}>참여 중인 벙</Text>
      {failed && <Text style={styles.sub}>참여 중인 벙을 불러오지 못했어요.</Text>}
      {rides?.length === 0 && <Text style={styles.sub}>참여 중인 벙이 없어요.</Text>}
      {rides?.map((ride) => (
        <RideCard key={ride.id} ride={ride} />
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  list: { gap: 12 },
  title: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.large },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
});
