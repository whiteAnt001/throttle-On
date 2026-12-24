import { StyleSheet, View } from 'react-native';
import Svg, { Path } from 'react-native-svg';

import { colors } from '@/theme';

const road = 'M 150 -20 C 130 50, 220 70, 270 62 S 350 90, 300 130 S 260 190, 330 250';

export function RoadLines() {
  return (
    <View style={[StyleSheet.absoluteFill, styles.box]}>
      <Svg width="100%" height="100%" viewBox="0 0 350 220" preserveAspectRatio="xMaxYMid slice">
        <Path d={road} stroke={colors.road} strokeWidth={34} fill="none" />
        <Path
          d={road}
          stroke={colors.onAccentSub}
          strokeWidth={1.5}
          strokeDasharray="10 10"
          fill="none"
        />
      </Svg>
    </View>
  );
}

const styles = StyleSheet.create({
  box: { pointerEvents: 'none' },
});
