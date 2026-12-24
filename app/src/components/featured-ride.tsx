import { Link } from 'expo-router';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import type { Ride } from '@/api/rides';
import { RoadLines } from '@/components/road-lines';
import { colors, font, fontSize, radius } from '@/theme';

export function FeaturedRide({ ride }: { ride: Ride }) {
  return (
    <Link href={{ pathname: '/rides/[id]', params: { id: ride.id } }} asChild>
      <Pressable style={styles.card}>
        <RoadLines />
        <Text style={styles.sub}>추천 벙</Text>
        <View style={styles.bottom}>
          <Text style={styles.destination}>{ride.destination}</Text>
          <Text style={styles.sub}>
            {ride.departureTime} {ride.meetingPoint ?? ride.region}
          </Text>
        </View>
      </Pressable>
    </Link>
  );
}

const styles = StyleSheet.create({
  card: {
    minHeight: 210,
    padding: 20,
    borderRadius: radius,
    overflow: 'hidden',
    justifyContent: 'space-between',
    backgroundColor: colors.accent,
  },
  bottom: { gap: 6, paddingRight: 90 },
  destination: { color: colors.onAccent, fontFamily: font.medium, fontSize: fontSize.greeting },
  sub: { color: colors.onAccentSub, fontFamily: font.regular, fontSize: fontSize.small },
});
