package com.linkdrop.mobile;
public class DownloadSpecTest {
 public static void main(String[] args){
  String[][] samples={{"https://youtu.be/abc","YouTube"},{"https://www.youtube.com/shorts/abc","YouTube"},{"https://www.instagram.com/reel/abc/","Instagram"},{"https://vkvideo.ru/video-1_2","VK Видео"},{"https://vk.com/video-1_2","VK Видео"},{"https://rutube.ru/video/abc/","Rutube"},{"https://www.kinopoisk.ru/film/1/","Кинопоиск"}};
  for(String[] s:samples){assert s[1].equals(DownloadSpec.platform(s[0]));assert s[0].equals(DownloadSpec.extract("Поделиться: "+s[0]));}
  assert DownloadSpec.extract("https://youtube.com.evil.example/x")==null;
  assert DownloadSpec.extract("https://youtube.com@evil.example/x")==null;
  assert DownloadSpec.extract("not a link")==null;
  assert DownloadSpec.validProxy("socks5://127.0.0.1:1080");assert DownloadSpec.validProxy("");assert !DownloadSpec.validProxy("socks5://host");
  assert DownloadSpec.format(720).contains("height<=720");assert !DownloadSpec.format(0).contains("height");
  System.out.println("DownloadSpec: all checks passed");
 }
}
