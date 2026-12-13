from fastapi.testclient import TestClient
from main import app
c=TestClient(app)
def test_geometry():
    r=c.post('/geometry',json={'length':10,'width':5,'height':3}); assert r.status_code==200; assert r.json()['floor_area']==50; assert len(r.json()['vertices'])==8
def test_invalid():
    assert c.post('/geometry',json={'length':0,'width':5,'height':3}).status_code==422
