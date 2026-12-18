# Face Recognition Kotlin â€” version améliorée

Application Android pÃ©dagogique intÃ©grant FaceSDK : import dâ€™un visage, profils locaux et comparaison avec la camÃ©ra. Le moteur biomÃ©trique est fourni par le SDK tiers ; ce projet ne dÃ©veloppe pas son propre modÃ¨le.

Cette version apporte une validation des seuils, une confirmation sur trois observations concordantes, des messages de dÃ©cision explicites, une meilleure gestion de la camÃ©ra et des permissions, ainsi que le chiffrement des images et empreintes locales avec Android Keystore. Les rÃ©sultats restent Ã  Ã©valuer sur un tÃ©lÃ©phone compatible avec des participants consentants.

Aucun chiffre de prÃ©cision, rÃ©sistance aux attaques ou temps de rÃ©ponse global nâ€™est revendiquÃ©. Lâ€™activation valide du SDK est nÃ©cessaire. Cette copie nâ€™a pas Ã©tÃ© publiÃ©e.

## Ouvrir et compiler

Ouvrir ce dossier dans Android Studio. Utiliser Java 17 et Android SDK 35. DÃ©finir le chemin du SDK dans `local.properties` (fichier privÃ©, ignorÃ© par Git).

```powershell
./gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

APK de dÃ©veloppement : `app/build/outputs/apk/debug/app-debug.apk`. Les bibliothÃ¨ques natives livrÃ©es ciblent ARM ; la camÃ©ra et lâ€™activation du SDK doivent Ãªtre vÃ©rifiÃ©es sur appareil.

## Documentation

- [AmÃ©liorations, limites et protocole dâ€™Ã©valuation](docs/LOCAL_IMPROVEMENTS.md)
- [ModÃ¨le CSV vide pour des essais privÃ©s](docs/trials-template.csv)

```powershell
python -m unittest discover -s tools/tests -v
python tools/evaluate_scores.py private-trials/trials.csv --thresholds 0.6,0.7,0.8,0.9
```

Les essais unitaires utilisent des donnÃ©es techniques synthÃ©tiques. Ils ne constituent pas une mesure des performances de reconnaissance. Ne pas publier de donnÃ©es biomÃ©triques ni les essais individuels.
