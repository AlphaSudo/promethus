PS C:\Java Developer\promethus> wsl -d Ubuntu                                                            

cm@DESKTOP-JORTE5N:/mnt/c/Java Developer/promethus$ sudo k3s kubectl get nodes
[sudo] password for cm: 
NAME              STATUS   ROLES           AGE    VERSION
desktop-jorte5n   Ready    control-plane   5d2h   v1.34.3+k3s3

4. powersell ====admin====

PS C:\WINDOWS\system32> cd "C:\Java Developer\promethus"
PS C:\Java Developer\promethus> .\scripts\k3s-connect.ps1

  Next steps:
    tilt up --stream=true
    cd dashboard ; npm run dev




Good Evening, user33
ID: 60054d6c-4b95-498b-acb0-6cb2d35e9a04