KARATE AR - UNITY STARTER (Android)
===================================

यह एक playable starter scaffold है, compiled APK या पूरा production game नहीं।
इसमें camera permission flow, AR/Mirror mode selection, virtual opponent placement,
basic fight UI, timer/score/health और Animator trigger hooks दिए गए हैं।

जरूरी बात:
- कैमरा चालू होने से अपने-आप body/pose tracking नहीं होती।
- असली body tracking के लिए अलग pose-estimation package/model (जैसे MoveNet या
  MediaPipe Unity integration) जोड़ना होगा। PoseGestureReceiver.cs में integration
  के लिए public methods दिए गए हैं।
- फिलहाल Punch/Kick/Block/Dodge के लिए UI buttons दिए गए हैं ताकि prototype तुरंत test हो।
- गेम केवल virtual sports training/sparring के लिए है। किसी वास्तविक व्यक्ति पर वार न करें।

TESTED TARGET / SETUP
---------------------
Suggested: Unity 2022.3 LTS, Android Build Support.
Packages:
1) AR Foundation 5.x
2) ARCore XR Plugin 5.x
3) XR Plugin Management

Project setup:
1. नया 3D (URP optional) Unity project बनाएं।
2. Package Manager से AR Foundation और ARCore XR Plugin install करें।
3. Project Settings > XR Plug-in Management > Android में ARCore enable करें।
4. Scene में GameObject "AR Session" बनाकर ARSession component लगाएं।
5. GameObject "XR Origin" बनाएं:
   - AR Session Origin / XR Origin (AR) setup via AR Foundation template
   - child Camera पर Camera, AudioListener, ARCameraManager और ARCameraBackground हों।
   - XR Origin पर ARRaycastManager component लगाएं।
6. एक Capsule या अपने stylized karate character prefab को बनाएं।
   - Animator जोड़ें।
   - Animator Controller में triggers बनाएं: Punch, Kick, Block, Dodge, Hit, Win, Lose.
   - Character prefab के root पर FighterController लगाएं।
7. UI Canvas बनाएं:
   - Buttons: AR Mode, Mirror Mode, Place/Reset, Punch, Kick, Block, Dodge, Pause
   - Text/TMP labels: status, timer, player health, opponent health, score
   - Buttons के OnClick को संबंधित public methods से जोड़ें।
8. Scene में empty GameObject "GameManager" पर KarateGameManager लगाएं।
   - opponentPrefab, cameraTransform, statusText, timerText, health texts, scoreText,
     modePanel, fightPanel assign करें।
   - arRaycastManager में XR Origin का ARRaycastManager assign करें।
9. FighterController को player और opponent prefab पर लगाएं।
   - opponent prefab में isOpponent = true रखें।
10. Build Settings में Android चुनें; Minimum API level ARCore-supported रखें।
11. Android device पर install करके camera permission स्वीकार करें।

AR MODE:
- Camera permission के बाद स्क्रीन पर camera background आता है।
- Place button दबाकर detected plane पर tap करें; virtual opponent वहाँ spawn होगा।
- अगर plane detection setup नहीं है, तो fallback placement camera के सामने होगा।

MIRROR MODE:
- Camera permission के बाद camera background चालू रहेगा।
- Virtual opponent कैमरे के सामने fixed distance पर रखा जाएगा।
- Mirror-style UI और training controls दिखेंगे।

BODY TRACKING NEXT STEP:
Pose-estimation SDK से body landmarks लें और:
- left/right wrist velocity + elbow angle => punch gesture
- knee/ankle trajectory + hip stability => kick gesture
- forearm position => block gesture
- torso/hip lateral movement => dodge gesture
फिर PoseGestureReceiver.NotifyPunch/NotifyKick/... call करें।
Gesture debounce/cooldown जरूर रखें ताकि एक gesture बार-बार trigger न हो।

SAFETY:
- आसपास पर्याप्त खाली जगह रखें।
- कैमरे के सामने केवल virtual opponent रहेगा; किसी वास्तविक व्यक्ति के साथ contact combat नहीं।
- यह prototype fitness/sports-style virtual play है, self-defence instruction नहीं।
