<?php
/**
 * =========================================================
 *  MAXX STORES - APK AUTO-DOWNLOADER (INFINITY FREE ROUTER)
 * =========================================================
 * 
 * Este arquivo serve como uma "Ponte Invisível". 
 * O Downloader AFTVnews bate aqui e este código redireciona 
 * instantaneamente para o link imortal do GitHub Releases.
 * 
 */

// Se a InfinityFree tentar passar o cheque de Cloudflare/Cookies deles (?i=1), a gente processa normal.
$base_github_url = "https://github.com/tvmaxxplayer-app/maxxplayer/releases/latest/download/";

// Arquivo padrão de download (Puxando a versão V8, que é o mplayer Universal / Moderno)
$target_file = "mplayer-v1.3.0.apk";

// BÔNUS VIP:
// Se você amanhã quiser fazer um código separado no AFTVNews para a galera que tem
// MXQ Pro ou TV Box antiga, é só você cadastrar lá a URL:
// https://maxxstores.free.nf/?v=a7
// Se o PHP ler que tem "?v=a7", ele automaticamente puxa o arquivo da versão ARMv7!!
if (isset($_GET['v']) && $_GET['v'] === 'a7') {
    $target_file = "mplayer-a7-v1.3.0.apk";
}

// Constrói o Link Final oficial e silencioso
$final_download_link = $base_github_url . $target_file;

// Elimina qualquer cache de servidor para não dar erro
header("Cache-Control: no-store, no-cache, must-revalidate, max-age=0");
header("Cache-Control: post-check=0, pre-check=0", false);
header("Pragma: no-cache");

// Dispara a Ordem de Redirecionamento Brutal (302 Found)
header("HTTP/1.1 302 Found");
header("Location: " . $final_download_link);
header("Connection: close");

// Finaliza a carga no servidor. Não imprime nenhum Byte de HTML.
exit();
?>
