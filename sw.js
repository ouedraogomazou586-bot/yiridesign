const V="yiri-v560",LIB="yiri-lib";
const FILES=["./","index.html","ui-img.js","manifest.webmanifest","ic192.png","ic512.png","assets/sign-logo.png","i18n.js","i18n-en.js","i18n-es.js","i18n-pt.js","i18n-ar.js","i18n-de.js","i18n-zh.js","conditions.html","confidentialite.html"];
const WAIT=2500; // si le réseau tarde plus de 2,5 s, on ouvre tout de suite la copie enregistrée
self.addEventListener("install",e=>{e.waitUntil(caches.open(V).then(c=>Promise.all(FILES.map(f=>c.add(f).catch(()=>{})))).then(()=>self.skipWaiting()));
 // v391 : le modèle de détourage (4,5 Mo) n'est plus téléchargé d'office ; il l'est au premier détourage, puis gardé
});
// le cache « yiri-lib » (bibliothèque d'images, modèle de détourage) n'est jamais effacé par une mise à jour
self.addEventListener("activate",e=>{e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x!==V&&x!==LIB&&x!=="yiri-share").map(x=>caches.delete(x)))).then(()=>self.clients.claim()));});
function fromCache(req){return caches.open(V).then(c=>c.match(req,{ignoreSearch:true}).then(m=>m||(req.mode==="navigate"?c.match("index.html").then(i=>i||c.match("./")):null)));}
function isLib(u){const p=new URL(u).pathname;return /\/(assets|models|lib|test_scanic)\//.test(p)||/u2netp_256\.bin$/.test(p);}
function isFace(u){return /^https:\/\/cdn\.jsdelivr\.net\/npm\/@huggingface\/transformers@/.test(u)||/^https:\/\/cdn\.jsdelivr\.net\/npm\/onnxruntime-web@/.test(u)||/^https:\/\/cdn\.jsdelivr\.net\/npm\/@mediapipe\/tasks-vision@/.test(u)||/^https:\/\/storage\.googleapis\.com\/mediapipe-models\/face_detector\//.test(u);}
// « Partager vers YiriDesign » : les photos partagées depuis la galerie ou WhatsApp sont gardées un instant, puis l'application s'ouvre
self.addEventListener("fetch",e=>{if(e.request.method!=="POST"||!new URL(e.request.url).pathname.endsWith("/share-target"))return;
 e.respondWith((async()=>{let n=0;try{const f=await e.request.formData(),L=f.getAll("photos").filter(x=>x&&x.size).slice(0,6),c=await caches.open("yiri-share");for(const k of await c.keys())await c.delete(k);
  for(const x of L){await c.put("share/"+(n++),new Response(x,{headers:{"Content-Type":x.type||"image/jpeg"}}));}}catch(err){}
  return Response.redirect(new URL("./?shared="+n,self.registration.scope).href,303);})());});
self.addEventListener("fetch",e=>{if(e.request.method!=="GET")return;
 // v395 : le fichier APK (gros) se télécharge directement, jamais gardé en mémoire
 if(/\.apk(\?|$)/.test(e.request.url))return;
 // détecteur de visage (MediaPipe) : téléchargé une fois avec internet, puis disponible sans internet
 if(isFace(e.request.url)){e.respondWith(caches.open(LIB).then(c=>c.match(e.request.url).then(m=>m||fetch(e.request).then(r=>{if(r&&r.ok&&r.status===200){c.put(e.request.url,r.clone());}return r;}))));return;}
 if(new URL(e.request.url).origin!==self.location.origin)return;
 // images de la bibliothèque et modèle IA : copie enregistrée d'abord (gros fichiers, ils ne changent presque jamais)
 if(isLib(e.request.url)){
  e.respondWith(caches.open(LIB).then(c=>c.match(e.request.url).then(m=>m||fetch(e.request).then(r=>{if(r&&r.ok&&r.status===200){c.put(e.request.url,r.clone());}return r;}))));
  return;}
 const net=fetch(e.request).then(r=>{if(r&&r.ok){const k=r.clone();caches.open(V).then(c=>c.put(e.request,k));}return r;});
 e.respondWith(new Promise(res=>{
  let done=false;
  const t=setTimeout(()=>{fromCache(e.request).then(m=>{if(m&&!done){done=true;res(m);}});},WAIT);
  net.then(r=>{if(!done){done=true;clearTimeout(t);res(r);}}).catch(()=>{clearTimeout(t);if(!done){fromCache(e.request).then(m=>{if(!done){done=true;res(m||Response.error());}});}});
 }));
 e.waitUntil(net.catch(()=>{}));});

// Notifications (Web Push) : affichage du message et ouverture de l'application au bon endroit
self.addEventListener("push",e=>{let d={};try{d=e.data?e.data.json():{};}catch(x){d={title:"YiriDesign",body:e.data?e.data.text():""};}
 e.waitUntil(self.registration.showNotification(d.title||"YiriDesign",{body:d.body||"",icon:"ic192.png",badge:"ic192.png",data:{url:d.url||"./"}}));});
self.addEventListener("notificationclick",e=>{e.notification.close();const u=new URL((e.notification.data&&e.notification.data.url)||"./",self.registration.scope).href;
 e.waitUntil(clients.matchAll({type:"window",includeUncontrolled:true}).then(L=>{for(const c of L){if("focus" in c){c.navigate(u).catch(()=>{});return c.focus();}}return clients.openWindow(u);}));});
