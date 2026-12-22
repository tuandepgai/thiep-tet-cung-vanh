import os,base64,os,sys,requests
K=os.environ['GEMINI_API_KEY']
imgs=[sys.argv[2],'/home/user/pilot/khach2-mat.jpg']
pr=f"""Edit image 1. Replace ONLY {sys.argv[3]} with the real person in image 2, drawn in exactly the same style as image 1 (realistic 3D caricature, big head, photoreal skin and hair). Copy his face from image 2 exactly: face shape, eyes, eyebrows, nose, lips, skin tone, his messy swept-back dark-brown hair, and his rectangular half-rim glasses with thin silver lower frame. FACIAL HAIR: do NOT copy a light or thin moustache or stubble; make him clean-shaven. Only if he has a thick, clearly visible beard or moustache, add it in a soft light-brown tone, thin and subtle, never dark or jet-black. He must be instantly recognizable as the man in image 2. Keep his navy-blue ao dai, his pose, his expression, his hands and his position exactly as in image 1. HEAD AND GAZE (very important): image 2 is only for WHO the person is. Do NOT copy the head angle, eye direction or expression of image 2 (it is a selfie looking at the camera). Keep exactly the same head turn, head tilt, eye direction and facial expression as the original person in image 1: if they look at the baby or another character in image 1, they still look at exactly the same spot.
Keep EVERYTHING else in image 1 pixel-identical: all other people (same faces, hair, outfits, poses, expressions), all props, background, lighting, colors, framing and style. Do not add or remove anything. Square 1:1, no text."""
GAZE_EXTRA=os.environ.get("GAZE","")
if GAZE_EXTRA: pr+="\nEYES (most important): "+GAZE_EXTRA+" Check the pupils: they must clearly point there, not sideways at the same height and not at the camera."
mk=lambda f:{'inline_data':{'mime_type':'image/png' if f.endswith('png') else 'image/jpeg','data':base64.b64encode(open(f,'rb').read()).decode()}}
body={'contents':[{'parts':[mk(imgs[0]),mk(imgs[1]),{'text':pr}]}],'generationConfig':{'responseModalities':['IMAGE','TEXT'],'imageConfig':{'aspectRatio':'1:1','imageSize':'2K'}}}
r=requests.post('https://generativelanguage.googleapis.com/v1beta/models/gemini-3-pro-image:generateContent',headers={'x-goog-api-key':K},json=body,timeout=300)
print(r.status_code)
for c in r.json().get('candidates',[]):
  for p in c['content']['parts']:
    if 'inlineData' in p: open(sys.argv[1],'wb').write(base64.b64decode(p['inlineData']['data']));print('saved')
