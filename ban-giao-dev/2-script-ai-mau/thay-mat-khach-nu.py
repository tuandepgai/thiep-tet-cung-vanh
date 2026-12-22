import os,base64,os,sys,requests
K=os.environ['GEMINI_API_KEY']
base,face,who,out=sys.argv[1:5]
pr=f"""Edit image 1. Replace ONLY {who} with the real young woman in image 2, drawn in exactly the same style as image 1 (realistic 3D caricature, big head, photoreal skin and hair). Copy her face from image 2 exactly: face shape, eyes, eyebrows, nose, lips, skin tone, her long straight black hair with soft side bangs, and her thin clear rose-gold geometric glasses. She must be instantly recognizable as the woman in image 2. She now wears an elegant yellow women's ao dai with white trousers. She keeps the same action, pose and big joyful expression, but as a young woman she is a little shorter (shorter legs and torso, SAME big head size). HEAD AND GAZE (very important): image 2 is only for WHO the person is. Do NOT copy the head angle, eye direction or expression of image 2 (it is a selfie looking at the camera). Keep exactly the same head turn, head tilt, eye direction and facial expression as the original person in image 1: if they look at the baby or another character in image 1, they still look at exactly the same spot.
Keep EVERYTHING else in image 1 identical: all other people (same faces, hair, outfits, poses, expressions), props, background, lighting, colors, framing and style. Do not add or remove anything. Square 1:1, no text."""
GAZE_EXTRA=os.environ.get("GAZE","")
if GAZE_EXTRA: pr+="\nEYES (most important): "+GAZE_EXTRA+" Check the pupils: they must clearly point there, not sideways at the same height and not at the camera."
mk=lambda f:{'inline_data':{'mime_type':'image/png' if f.endswith('png') else 'image/jpeg','data':base64.b64encode(open(f,'rb').read()).decode()}}
body={'contents':[{'parts':[mk(base),mk(face),{'text':pr}]}],'generationConfig':{'responseModalities':['IMAGE','TEXT'],'imageConfig':{'aspectRatio':'1:1','imageSize':'2K'}}}
r=requests.post('https://generativelanguage.googleapis.com/v1beta/models/gemini-3-pro-image:generateContent',headers={'x-goog-api-key':K},json=body,timeout=300)
print(out,r.status_code)
for c in r.json().get('candidates',[]):
  for p in c['content']['parts']:
    if 'inlineData' in p: open(out,'wb').write(base64.b64decode(p['inlineData']['data']));print('saved')
