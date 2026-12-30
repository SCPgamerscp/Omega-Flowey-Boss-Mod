# BGM差し替えガイド（Replaceable BGM Guide）

このMODには、著作権に配慮してPythonで完全オリジナル合成した **仮BGM（5曲）** が同梱されています。
お好みのBGM（自作音源など）に差し替える場合は、以下の手順だけで**プログラムの変更なし**に交換できます。

## 差し替え方法（方法A：リソースパックで上書き — 推奨）

1. 任意のフォルダ（例: `my_omega_bgm`）を作成し、`pack.mcmeta` を置きます:
   ```json
   {
     "pack": {
       "pack_format": 15,
       "description": "Omega Flowey Custom BGM Pack"
     }
   }
   ```
2. `assets/omega_flowey_boss/sounds/music/` フォルダを作り、下記のファイル名で `.ogg` ファイルを配置します。
3. Minecraft の `resourcepacks/` に入れて有効化します。

## 差し替え方法（方法B：JAR内のOGGを直接置換）

MOD JAR（`omega_flowey_boss-1.20.1-1.0.0.jar`）をZIPとして開き、
`assets/omega_flowey_boss/sounds/music/` 内の `.ogg` を同名で上書きします。

## 対象BGMファイル一覧

| ファイル名 | 再生シーン | SoundEvent ID | 推奨設定 |
|---|---|---|---|
| `intro.ogg` | 野生フラウィー会話・変身イントロ | `omega_flowey_boss:music.intro` | Ogg Vorbis / 44.1kHz |
| `phase_normal.ogg` | オメガフラウィー通常戦（Cycle 1〜6） | `omega_flowey_boss:music.phase_normal` | Ogg Vorbis / 44.1kHz / ループ推奨 |
| `soul_minigame.ogg` | 6つのソウル攻撃ミニゲーム | `omega_flowey_boss:music.soul_minigame` | Ogg Vorbis / 44.1kHz / ループ推奨 |
| `finale.ogg` | フィナーレ（DEFENSE=0 & 6ソウル共闘） | `omega_flowey_boss:music.finale` | Ogg Vorbis / 44.1kHz / ループ推奨 |
| `gameover_mercy.ogg` | 偽ゲームオーバー・瀕死FIGHT/MERCY画面 | `omega_flowey_boss:music.gameover_mercy` | Ogg Vorbis / 44.1kHz |

## ffmpeg での変換コマンド例

```bash
# MP3 や WAV を Minecraft 向け Ogg Vorbis (44.1kHz, ステレオ) に変換
ffmpeg -i your_track.mp3 -ar 44100 -ac 2 -c:a libvorbis -q:a 5 phase_normal.ogg
```

## SE（効果音）について

効果音は `assets/omega_flowey_boss/sounds/sfx/` に配置されています。
こちらも同様にリソースパックで個別差し替えが可能です。
