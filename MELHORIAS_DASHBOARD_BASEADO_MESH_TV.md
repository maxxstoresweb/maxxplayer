# Melhorias do Dashboard Baseadas na Análise do MESH TV

## 🎯 Melhorias Recomendadas

### 1. **Adicionar Números dos Canais**

**Problema Atual**: Os canais não mostram seus números (ex: 1, 2, 3...)

**Solução**:
```kotlin
@Composable
fun ChannelItemCard(
    channel: ChannelGroup,
    channelNumber: Int,  // NOVO
    isSelected: Boolean,
    isFocused: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(45.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (isSelected) Color(0xFFFF6A00).copy(alpha = 0.3f) else Color(0xFF2A2A2A)
            )
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = Color(0xFFFF6A00),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable { onSelect() }
            .padding(6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // NOVO: Número do canal
            Text(
                text = channelNumber.toString(),
                fontSize = 10.sp,
                color = Color(0xFFFF6A00),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(20.dp),
                textAlign = TextAlign.Center
            )

            // Logo do canal
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1A1A1A)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = channel.logo,
                    contentDescription = channel.baseName,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    contentScale = ContentScale.Fit
                )
            }

            // Nome do canal
            Text(
                text = channel.baseName,
                fontSize = 9.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
```

### 2. **Adicionar Indicador de Transmissão ao Vivo**

**Problema Atual**: Não há indicação visual de que o canal está transmitindo ao vivo

**Solução**:
```kotlin
@Composable
fun LiveIndicator(
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(
                color = Color(0xFFFF6A00),
                shape = RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(Color.White, shape = CircleShape)
        )
        Text(
            text = "AO VIVO",
            fontSize = 8.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}
```

### 3. **Melhorar Separação Visual com Divisores**

**Problema Atual**: Itens da lista não têm separação clara

**Solução**:
```kotlin
@Composable
fun ChannelListColumn(
    channels: List<ChannelGroup>,
    selectedChannelIndex: Int,
    isFocused: Boolean,
    onChannelSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color(0xFF1e000000))
            .padding(8.dp)
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = Color(0xFFFF6A00),
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        // Header
        Text(
            text = "Canais",
            fontSize = 12.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Lista de canais
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            items(channels.size) { index ->
                val channel = channels[index]
                
                Column {
                    ChannelItemCard(
                        channel = channel,
                        channelNumber = index + 1,  // NOVO
                        isSelected = selectedChannelIndex == index,
                        isFocused = isFocused && selectedChannelIndex == index,
                        onSelect = { onChannelSelect(index) }
                    )
                    
                    // NOVO: Divisor entre itens
                    if (index < channels.size - 1) {
                        Divider(
                            color = Color(0xFF3A3A3A),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
```

### 4. **Adicionar Scroll de Marquee para Nomes Longos**

**Problema Atual**: Nomes longos são cortados sem animação

**Solução**:
```kotlin
@Composable
fun MarqueeText(
    text: String,
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier
) {
    var offset by remember { mutableStateOf(0f) }
    
    LaunchedEffect(text) {
        val animation = Animatable(0f)
        animation.animateTo(
            targetValue = -500f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            )
        )
    }
    
    Text(
        text = text,
        fontSize = fontSize,
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}
```

### 5. **Melhorar Feedback Visual de Foco**

**Problema Atual**: Borda de foco é muito sutil

**Solução**:
```kotlin
@Composable
fun FocusedBox(
    isFocused: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                color = if (isFocused) Color(0xFFFF6A00) else Color(0xFF3A3A3A),
                shape = RoundedCornerShape(8.dp)
            )
            .shadow(
                elevation = if (isFocused) 8.dp else 0.dp,
                shape = RoundedCornerShape(8.dp),
                spotColor = Color(0xFFFF6A00).copy(alpha = 0.3f)
            )
    ) {
        content()
    }
}
```

### 6. **Adicionar Informações de Bateria no Topo**

**Problema Atual**: Não há indicador de bateria

**Solução**:
```kotlin
@Composable
fun TopBar(
    channelName: String,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onInfoClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(Color(0xFF1A1A1A))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Botão voltar
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Voltar",
                tint = Color.White
            )
        }

        // Título do canal
        Text(
            text = channelName,
            fontSize = 14.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )

        // Bateria (NOVO)
        BatteryIndicator()

        // Favoritar
        IconButton(onClick = onFavoriteClick) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favoritar",
                tint = if (isFavorite) Color(0xFFFF6A00) else Color.White
            )
        }

        // Info
        IconButton(onClick = onInfoClick) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Informações",
                tint = Color.White
            )
        }
    }
}

@Composable
fun BatteryIndicator(modifier: Modifier = Modifier) {
    val batteryLevel = remember { mutableStateOf(85) }
    
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(10.dp)
                .border(1.dp, Color.White, RoundedCornerShape(2.dp))
                .padding(1.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(batteryLevel.value / 100f)
                    .background(
                        color = when {
                            batteryLevel.value > 50 -> Color(0xFF4CAF50)
                            batteryLevel.value > 20 -> Color(0xFFFFC107)
                            else -> Color(0xFFF44336)
                        }
                    )
            )
        }
        Text(
            text = "${batteryLevel.value}%",
            fontSize = 8.sp,
            color = Color.White
        )
    }
}
```

### 7. **Adicionar Suporte a Favoritos**

**Problema Atual**: Não há sistema de favoritos

**Solução**:
```kotlin
@Composable
fun ChannelItemCard(
    channel: ChannelGroup,
    channelNumber: Int,
    isSelected: Boolean,
    isFocused: Boolean,
    isFavorite: Boolean,  // NOVO
    onSelect: () -> Unit,
    onFavoriteToggle: () -> Unit,  // NOVO
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(45.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (isSelected) Color(0xFFFF6A00).copy(alpha = 0.3f) else Color(0xFF2A2A2A)
            )
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = Color(0xFFFF6A00),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable { onSelect() }
            .padding(6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Número
            Text(
                text = channelNumber.toString(),
                fontSize = 10.sp,
                color = Color(0xFFFF6A00),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(20.dp),
                textAlign = TextAlign.Center
            )

            // Logo
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1A1A1A)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = channel.logo,
                    contentDescription = channel.baseName,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    contentScale = ContentScale.Fit
                )
            }

            // Nome
            Text(
                text = channel.baseName,
                fontSize = 9.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // NOVO: Ícone de favorito
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favorito",
                tint = if (isFavorite) Color(0xFFFF6A00) else Color(0xFF888888),
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onFavoriteToggle() }
            )
        }
    }
}
```

## 📋 Checklist de Implementação

- [ ] Adicionar números dos canais
- [ ] Adicionar indicador "AO VIVO"
- [ ] Adicionar divisores entre itens
- [ ] Melhorar feedback visual de foco
- [ ] Adicionar indicador de bateria
- [ ] Implementar sistema de favoritos
- [ ] Adicionar scroll de marquee para nomes longos
- [ ] Adicionar animações de transição
- [ ] Melhorar performance com lazy loading
- [ ] Adicionar suporte a múltiplas qualidades de vídeo

## 🎨 Paleta de Cores Recomendada

```kotlin
object MeshTvColors {
    val Background = Color(0xFF0A0A0A)
    val Surface = Color(0xFF1A1A1A)
    val SurfaceVariant = Color(0xFF2A2A2A)
    val Primary = Color(0xFFFF6A00)  // Laranja
    val OnBackground = Color(0xFFFFFFFF)
    val OnSurface = Color(0xFFE5E5E5)
    val Disabled = Color(0xFF888888)
    val Error = Color(0xFFF44336)
    val Success = Color(0xFF4CAF50)
    val Warning = Color(0xFFFFC107)
}
```

## 🚀 Próximos Passos

1. Implementar as melhorias visuais
2. Adicionar sistema de favoritos
3. Implementar cache de canais
4. Adicionar suporte a múltiplas qualidades
5. Otimizar performance
6. Testar em diferentes resoluções de tela
7. Adicionar testes unitários

---

**Nota**: Todas as melhorias mantêm a compatibilidade com a navegação D-Pad existente e não quebram a funcionalidade atual.
