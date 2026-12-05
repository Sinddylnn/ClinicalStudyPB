import { Text, View } from 'react-native';
import { useLocalSearchParams } from 'expo-router';

export default function DetalheEstudoScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();

  return (
    <View>
      <Text>Detalhe do estudo: {id}</Text>
    </View>
  );
}