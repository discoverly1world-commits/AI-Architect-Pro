from fastapi import FastAPI
from pydantic import BaseModel, Field
app = FastAPI(title='AI Architect Pro geometry service')
class Envelope(BaseModel):
    length: float = Field(gt=0, le=10000)
    width: float = Field(gt=0, le=10000)
    height: float = Field(gt=0, le=10000)
@app.get('/health')
def health(): return {'status':'ok','ai_available':False}
@app.post('/geometry')
def geometry(e: Envelope):
    l,w,h=e.length,e.width,e.height
    return {'units':'m','source':'manual','floor_area':l*w,'vertices':[[x,y,z] for z in (0,h) for x,y in ((0,0),(l,0),(l,w),(0,w))], 'faces':[[0,3,2,1],[4,5,6,7],[0,1,5,4],[1,2,6,5],[2,3,7,6],[3,0,4,7]],'warning':'Concept envelope only; not a structural design.'}
