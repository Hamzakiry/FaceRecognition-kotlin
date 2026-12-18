# AmÃƒÂ©liorations locales - dÃƒÂ©cembre 2026

Le projet initial est une intÃƒÂ©gration Android/Kotlin de FaceSDK. Les traitements biomÃƒÂ©triques restent fournis par ce SDK ; son activation valide est nÃƒÂ©cessaire. Aucune clÃƒÂ© ni vÃƒÂ©rification de licence nÃ¢â‚¬â„¢a ÃƒÂ©tÃƒÂ© remplacÃƒÂ©e ou contournÃƒÂ©e.

## Modifications
- Validation centralisÃƒÂ©e des seuils : valeurs finies de 0 ÃƒÂ  1, valeur de repli si une prÃƒÂ©fÃƒÂ©rence existante est illisible. NaN et Infinity refusÃƒÂ©s.
- DÃƒÂ©cision explicite : aucun profil, aucun visage, plusieurs visages, prÃƒÂ©sence insuffisante, profil inconnu ou correspondance. Un seul visage et trois observations concordantes consÃƒÂ©cutives sont nÃƒÂ©cessaires avant lÃ¢â‚¬â„¢ouverture du rÃƒÂ©sultat. Ce filtre nÃ¢â‚¬â„¢est pas une preuve dÃ¢â‚¬â„¢amÃƒÂ©lioration de prÃƒÂ©cision.
- CamÃƒÂ©ra : dÃƒÂ©marrage uniquement quand lÃ¢â‚¬â„¢activitÃƒÂ© est active et la permission accordÃƒÂ©e, arrÃƒÂªt en pause, protection contre les traitements concurrents et les rÃƒÂ©sultats tardifs dÃ¢â‚¬â„¢une ancienne session. Message lors du refus de permission et accÃƒÂ¨s aux rÃƒÂ©glages Android.
- Import : sÃƒÂ©lection dÃ¢â‚¬â„¢un document image, dÃƒÂ©codage bornÃƒÂ© (cÃƒÂ´tÃƒÂ© long au plus 1600 pixels), correction EXIF, traitement SDK hors du thread principal et erreurs visibles.
- EnrÃƒÂ´lement : information et accord explicite, alias du profil, contrÃƒÂ´le des doublons, un seul visage. Un import de photo ne prouve pas la prÃƒÂ©sence rÃƒÂ©elle dÃ¢â‚¬â„¢une personne.
- Stockage : images recadrÃƒÂ©es et empreintes chiffrÃƒÂ©es en AES-GCM avec une clÃƒÂ© Android Keystore. Migration transactionnelle de la base version 1 vers 2 ; aucune suppression automatique de lÃ¢â‚¬â„¢ancienne base en cas dÃ¢â‚¬â„¢erreur. Les alias restent des mÃƒÂ©tadonnÃƒÂ©es lisibles. Aucune promesse de stockage matÃƒÂ©riel ni de certification.
- Sauvegardes : base exclue des rÃƒÂ¨gles cloud et transfert ; sauvegarde Android dÃƒÂ©sactivÃƒÂ©e.
- Suppression : confirmation avant une suppression ou une remise ÃƒÂ  zÃƒÂ©ro. Liste actualisÃƒÂ©e aprÃƒÂ¨s succÃƒÂ¨s SQL, comparaison des noms par valeur, curseurs fermÃƒÂ©s.
- RÃƒÂ©sultat : scores arrondis, durÃƒÂ©e du traitement dÃ¢â‚¬â„¢une observation et rappel que la similaritÃƒÂ© nÃ¢â‚¬â„¢est pas une prÃƒÂ©cision mesurÃƒÂ©e.

## Ãƒâ€°valuation ÃƒÂ  effectuer
Utiliser uniquement des participants consentants, des alias et un tÃƒÂ©lÃƒÂ©phone compatible. SÃƒÂ©parer les participants et conditions servant ÃƒÂ  rÃƒÂ©gler les seuils de ceux de lÃ¢â‚¬â„¢ÃƒÂ©valuation finale. Ãƒâ€°valuer ÃƒÂ©clairage, pose, lunettes, refus camÃƒÂ©ra, photo sans visage, plusieurs visages et reprise aprÃƒÂ¨s pause.

Renseigner une copie privÃƒÂ©e de `trials-template.csv`, avec une ligne par essai et une vÃƒÂ©ritÃƒÂ© terrain indÃƒÂ©pendante (`same_person` = 1 ou 0). Ne pas publier les images, empreintes, profils ou essais individuels. La durÃƒÂ©e affichÃƒÂ©e mesure le traitement du frame, pas la latence complÃƒÂ¨te de capture ni le dÃƒÂ©lai nÃƒÂ©cessaire aux trois observations.

`python tools/evaluate_scores.py private-trials/trials.csv --thresholds 0.6,0.7,0.8,0.9`

LÃ¢â‚¬â„¢outil calcule les taux de faux acceptÃƒÂ©s (FAR) et faux rejetÃƒÂ©s (FRR) pour les seuils donnÃƒÂ©s. Il ne mesure pas la rÃƒÂ©sistance ÃƒÂ  toutes les attaques ni la logique temporelle des trois observations. Un type dÃ¢â‚¬â„¢essai absent donne un taux non calculable (null), jamais une prÃƒÂ©cision inventÃƒÂ©e. Aucun benchmark sur donnÃƒÂ©es rÃƒÂ©elles nÃ¢â‚¬â„¢est fourni.

## VÃƒÂ©rifications
`gradlew.bat :app:testDebugUnitTest :app:assembleDebug` avec Java 17 et Android SDK 35.
`python -m unittest discover -s tools/tests -v`

Le SDK natif embarquÃƒÂ© ne contient que des bibliothÃƒÂ¨ques ARM (arm64-v8a et armeabi-v7a). Un ÃƒÂ©mulateur x86 ne valide pas la reconnaissance rÃƒÂ©elle. Les essais camÃƒÂ©ra/Keystore/migration sur appareil doivent ÃƒÂªtre rÃƒÂ©alisÃƒÂ©s sÃƒÂ©parÃƒÂ©ment avant de considÃƒÂ©rer cette version comme validÃƒÂ©e de bout en bout.

Aucun envoi sur GitHub ni changement du portfolio public nÃ¢â‚¬â„¢est prÃƒÂ©vu pour cette phase locale.

## RÃ©sultats locaux du 18 dÃ©cembre 2026
- Compilation et gÃ©nÃ©ration de lâ€™APK debug rÃ©ussies (Java 17 / SDK 35).
- 4 tests de dÃ©cision et stabilisation rÃ©ussis ; le test dâ€™exemple initial passe Ã©galement.
- 3 tests Android de stockage rÃ©ussis sur Pixel 9 Pro Ã©mulÃ© / Android 16 : AES-GCM et altÃ©ration, migration SQLite, doublon et conservation des donnÃ©es corrompues. Le test de contexte initial passe Ã©galement.
- 3 tests Python de lâ€™analyse des essais rÃ©ussis.
- Ã‰cran de rÃ©sultat dÃ©filant et typographie en sp pour les scores ; pas de validation visuelle sur tÃ©lÃ©phone physique Ã  ce stade.
- Aucun essai biomÃ©trique rÃ©el, aucune mesure de FAR/FRR rÃ©elle et aucune publication.

## Essayer la version
TransfÃ©rer lâ€™APK debug sur un tÃ©lÃ©phone Android compatible ARM (Android 7 ou supÃ©rieur), puis lâ€™ouvrir pour une installation de test. Si Android signale une signature incompatible avec une ancienne version, ne pas dÃ©sinstaller avant dâ€™avoir dÃ©cidÃ© du sort des profils existants : une dÃ©sinstallation supprime les donnÃ©es locales. Lâ€™activation du SDK doit Ãªtre valide pour utiliser la comparaison.

En cas dâ€™erreur de stockage, ne pas effacer la base : le message est volontaire et la migration ne doit pas supprimer les profils pour masquer une erreur. Les donnÃ©es biomÃ©triques restent privÃ©es. Pour commencer les essais, utiliser uniquement son propre visage ou un participant consentant.
