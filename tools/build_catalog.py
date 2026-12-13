"""Build deterministic offline resources. Pass a source directory with pinned Showdown data/ and PokéAPI data/v2/csv/ (see NOTICE-data.txt)."""
import csv,re,sys,hashlib
from pathlib import Path
from collections import defaultdict
root=Path(sys.argv[1])/'data'
dest=Path(__file__).resolve().parents[1]/'app/src/main/resources/pokemeta'
dest.mkdir(parents=True,exist_ok=True)
def tab(path):
    with (root/'v2/csv'/f'{path}.csv').open(encoding='utf8') as f:
        return [r for r in list(csv.reader(f))[1:] if r]
def blocks(file):
    raw=(root/(file+'.ts')).read_text(encoding='utf8')
    return dict(re.findall(r'^\t"?(\w+)"?: \{\n(.*?)^\t\},',raw,re.M|re.S))
def field(b,k,default=''):
    m=re.search(r'^\t\t'+k+r': (.*?),?\s*$',b,re.M)
    return m[1].strip('"') if m else default
def norm(s):return re.sub('[^a-z0-9]','',s.lower().replace('é','e').replace('♀','f').replace('♂','m'))
def pairs(f):
    rows=tab(f)
    fr={i:r[0] for i,l,*r in rows if l=='5'}
    return {norm(r[0]):fr[i] for i,l,*r in rows if l=='9' and i in fr}
def save(name,rows):
    data=''.join('\t'.join(str(v).replace('\t',' ').replace('\n',' ') for v in row)+'\n' for row in rows).encode()
    (dest/(name+'.tsv')).write_bytes(data)
    print(name,len(rows),hashlib.sha256(data).hexdigest())
def legal(b):return field(b,'isNonstandard') in ('','null') and field(b,'tier')!='Illegal'
champ='mods/champions/'
for name in ['items','abilities','moves']:
    base=blocks(name)
    overrides=blocks(champ+name)
    prose=blocks('text/'+name)
    fr=pairs({'items':'item','abilities':'ability','moves':'move'}[name]+'_names')
    ids={r[0]:r[1] for r in tab('moves')}
    generation={norm(r[1]):r[2] for r in tab('moves')}
    out=[]
    for key,b in base.items():
        en=field(b,'name')
        if not en or int(field(b,'num','0'))<=0:continue
        mod=overrides.get(key,'')
        ml=legal(mod) if 'isNonstandard:' in mod else legal(b)
        desc=field(prose.get(key,''),'shortDesc')
        row=[key,en,fr.get(key,en),int(legal(b)),int(ml),desc]
        if name=='moves':
            if field(b,'type') not in 'Normal Fire Water Electric Grass Ice Fighting Poison Ground Flying Psychic Bug Rock Ghost Dragon Dark Steel Fairy'.split():continue
            slug=ids.get(field(b,'num'),key)
            if norm(slug)!=key:slug=re.sub('[^a-z0-9]+','-',en.lower()).strip('-')
            row += [slug,field(b,'type'),field(b,'category'),field(b,'basePower'),field(b,'priority','0'),field(b,'pp'),field(b,'accuracy'),field(b,'target'),int('contact: 1' in field(b,'flags')),field(b,'multihit'),int(bool(re.search('basePowerCallback|damageCallback|onBasePower|onModifyType|onModifyMove|damage: ',b))),field(mod,'basePower'),field(mod,'accuracy'),field(mod,'pp'),generation.get(key,'')]
        out.append(row)
    save(name,out)
species=tab('pokemon_species')
fr={r[0]:r[2] for r in tab('pokemon_species_names') if r[1]=='5'}
species={r[0]:r for r in species}
formfr={r[0]:r[3] for r in tab('pokemon_form_names') if r[1]=='5' and r[3]}
translations={r[3]:formfr[r[0]] for r in tab('pokemon_forms') if r[0] in formfr and r[5]=='1'}
api={norm(slug):(i,slug) for i,slug,*_ in tab('pokemon')}
default={r[2]:(r[0],r[1]) for r in tab('pokemon') if r[-1]=='1'}
dex=blocks('pokedex')
fmt=blocks('formats-data')
cf=blocks(champ+'formats-data')
ls=blocks('learnsets')
cl=blocks(champ+'learnsets')
def learn(key,d,visited=()):
    if not key or key in visited:return set()
    b=d.get(key,'')
    hits=set(re.findall(r'^\t\t\t(\w+): \[[^\n]*"9[MLTE]',b,re.M))
    data=dex.get(key,'')
    prev=norm(field(data,'prevo'))
    if d is ls and prev:hits |= learn(prev,d,visited+(key,))
    base=norm(field(data,'baseSpecies'))
    if not b and base and (field(data,'forme').startswith('Mega') or field(data,'changesFrom') or field(data,'battleOnly')):
        hits |= learn(base,d,visited+(key,))
    return hits
out=[]
used=set()
for key,b in dex.items():
    n=field(b,'num')
    if n not in species or key.endswith('gmax'):continue
    en=field(b,'name')
    base=field(b,'baseSpecies')
    form=field(b,'forme')
    p=api.get(key) or api.get(key+'breed') or api.get(key+'plumage') or api.get({'greninjabond':'greninjabattlebond','meowsticmmega':'meowsticmalemega','meowsticfmega':'meowsticfemalemega'}.get(key,''))
    if not p and not base:p=default.get(n)
    
    if not p:
        p=api.get({'basculegionf':'basculegionfemale','indeedeef':'indeedeefemale','meowsticf':'meowsticfemale','oinkolognef':'oinkolognefemale','urshifu':'urshifusinglestrike','darmanitanzen':'darmanitanzen','basculinbluestriped':'basculinbluestriped','ogerponwellspring':'ogerponwellspringmask','ogerponhearthflame':'ogerponhearthflamemask','ogerponcornerstone':'ogerponcornerstonemask'}.get(key,''))
    if not p or p[0] in used:
        if key in cf and legal(cf[key]):print('Unmapped Champions',key)
        continue
    i,slug=p
    used.add(i)
    stats=re.findall(r': (\d+)',field(b,'baseStats'))
    types=re.findall('"([^"]+)"',field(b,'types'))
    abilities=re.findall('"([^"]+)"',field(b,'abilities'))
    if len(stats)!=6 or not types or not abilities:raise ValueError(key)
    sp=species[n]
    name=fr.get(n,en)
    if form.startswith('Mega'):name='Méga-'+name+form[4:].replace('-',' ')
    elif base:name=translations.get(i,name+' '+form)
    category='NORMAL'
    tags=field(b,'tags')+' '+field(dex.get(norm(base),''),'tags')
    if form.startswith('Mega'):category='MEGA'
    elif 'Restricted Legendary' in tags:category='RESTRICTED'
    elif 'Mythical' in tags or sp[17]=='1':category='MYTHICAL'
    elif 'Paradox' in tags:category='PARADOX'
    elif sp[16]=='1' or 'Sub-Legendary' in tags:category='SUB_LEGENDARY'
    out.append([key,i,slug,n,sp[1],en,name,','.join(types),','.join(stats),','.join(abilities),category,field(b,'gen',sp[2]),field(b,'requiredItem'),int(bool(field(b,'battleOnly'))),field(fmt.get(key,''),'tier'),int(key in fmt and legal(fmt[key])),int(key in cf and legal(cf[key])),','.join(sorted(learn(key,ls))),','.join(sorted(learn(key,cl))),field(b,'requiredMove')])
save('species',out)
assert len({r[3] for r in out})==1025, set(species)-{r[3] for r in out}
assert len({r[2] for r in out})==len(out)
assert all(any(r[0]==s for r in out) for s in ['latias','primarina','zoroark','salamence','scizor','raichu','raichumegay'])

