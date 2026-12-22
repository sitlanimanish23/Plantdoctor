# Plant Doctor by STW Studio

## 1. Free AI key (2 minute)
aistudio.google.com/apikey -> Create API key. App ke Settings mein paste karna hai.

## 2. GitHub par daalo (sab files ROOT folder mein)
1. github.com -> New repository (naam: plant-doctor).
2. Add file -> Upload files. Is zip ki SAARI files (build.yml aur README.md samet) ek saath select karke upload karo. Koi folder mat banao.
3. Commit changes.
4. Add file -> Create new file. Naam mein likho: .github/workflows/build.yml
   (slash likhte hi folders ban jaate hain). build.yml ka poora text yahan paste karo. Commit.

## 3. APK banao
Actions tab -> "Build APK" chalega (6-10 minute). Khatam hone par Releases section mein
"Plant Doctor v1" khulega. Wahan app-debug.apk download karo aur phone mein install karo
("Install unknown apps" allow karna padega).

Dobara build chahiye? Actions -> Build APK -> Run workflow.

## 4. App chalu karo
Settings (gear icon) -> Gemini key paste -> Save + test.

## Files ka naam
Double underscore (__) folder ka matlab hai. Workflow upload ke baad unhe apne aap sahi folders mein rakh deta hai.
Jaise app__src__main__java__Screens.kt = app/src/main/java/Screens.kt
