import os, hmac, io, threading
from flask import Flask, request, Response, abort
from PIL import Image, ImageOps, ImageEnhance, ImageFilter
from rembg import remove, new_session
app = Flask(__name__)
app.config['MAX_CONTENT_LENGTH'] = 100 * 1024 * 1024
Image.MAX_IMAGE_PIXELS = 65_000_000
TOKEN = os.environ.get('STUDIO_TOKEN', '')
if not TOKEN: raise RuntimeError('STUDIO_TOKEN is required')
lock = threading.Lock()
session = None
@app.get('/health')
def health(): return {'status':'ok'}
@app.post('/process')
def process():
    global session
    if not hmac.compare_digest(request.headers.get('Authorization',''), 'Bearer '+TOKEN): abort(401)
    with lock:
        try:
            src = Image.open(io.BytesIO(request.get_data()))
            if src.format != 'JPEG' or src.width*src.height>60_000_000: abort(400)
            im = ImageOps.exif_transpose(src).convert('RGB')
        except (OSError, ValueError): abort(400)
        night = request.args.get('night') == '1'
        color = request.args.get('color','Natural')
        bokeh = request.args.get('bokeh','Off')
        strength = max(0,min(100,request.args.get('strength',0,type=int)))/100
        # Conservative single-frame tone and chroma enhancement, not multi-exposure HDR.
        im = ImageEnhance.Color(im).enhance({'Vivid':1.14,'Cinematic':.84,'Mono':0,'Natural':1.0,'Warm':1.02}.get(color,1))
        if night:
            im = im.filter(ImageFilter.MedianFilter(3))
            im = im.point([min(255,round(255*(i/255)**.85)) for i in range(256)]*3)
        if bokeh != 'Off' and strength:
            if session is None: session = new_session('u2netp',providers=['CPUExecutionProvider'])
            thumb = im.copy(); thumb.thumbnail((1024,1024))
            mask = remove(thumb,session=session,only_mask=True).convert('L')
            mask = mask.resize(im.size,Image.Resampling.BILINEAR).filter(ImageFilter.GaussianBlur(max(1,max(im.size)/1800)))
            mask = mask.point([round(255-(255-i)*strength) for i in range(256)])
            bg = im.copy(); bg.thumbnail((600,600)); bg=bg.filter(ImageFilter.GaussianBlur(7 if bokeh.startswith('Planar') else 15)).resize(im.size,Image.Resampling.BILINEAR)
            im = Image.composite(im,bg,mask)
        out=io.BytesIO(); im.save(out,'JPEG',quality=100,subsampling=0)
        return Response(out.getvalue(),mimetype='image/jpeg',headers={'Cache-Control':'no-store'})
