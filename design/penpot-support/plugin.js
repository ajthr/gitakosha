const designPageName = "Support & Daily Quote";
const links = {
  home: "https://gitakosha.org/",
  verse: "https://gitakosha.org/2/47/",
  repo: "https://github.com/ajthr/gitakosha",
  docs: "https://github.com/ajthr/gitakosha/tree/main/docs",
  feedback: "https://github.com/ajthr/gitakosha/issues",
};
const light = { bg:"#FAF7F2", surface:"#FFFFFF", alt:"#F3EEE5", ink:"#1F1D1A", muted:"#5A544C", border:"#E3DBCE", gold:"#9A5B13", soft:"#F5EBD9", strong:"#6E3F09" };
const dark = { bg:"#161411", surface:"#201D19", alt:"#29251F", ink:"#F0EADF", muted:"#C2B9AA", border:"#3A342B", gold:"#D89B49", soft:"#312516", strong:"#F2C278" };
const quote = "Your right is to action alone; never to its fruits at any time.";
const fullQuote = quote + " Do not be motivated by the fruits of action; nor let there be attachment to inaction.";
const verse = "Bhagavad Gītā 2.47";
const serif = "Crimson Pro";
const sans = "Inter";
const boards = [];

function scene(name,w,h,x,y,fill) {
  const shapes = [];
  boards.push({name,w,h,x,y,fill,shapes});
  return {
    box(name,x,y,w,h,fill,r=0,border,url) {
      shapes.push({kind:"box",name,x,y,w,h,fill,r,border,url});
    },
    text(value,x,y,w,size,fill,{family=sans,weight=400,line=1.3,name=value,url}={}) {
      shapes.push({kind:"text",name,value,x,y,w,size,fill,family,weight,line,url});
    },
  };
}

const actions = [
  { title:"Buy me a coffee", icon:"☕", detail:"Make a small, one-time contribution.", button:"Buy me a coffee" },
  { title:"Donate", icon:"♡", detail:"Give any amount to support the reader and its upkeep.", button:"Make a donation" },
  { title:"Sponsor", icon:"✦", detail:"Help sustain ongoing development and maintenance.", button:"Become a sponsor" },
];
const resources = [
  {title:"Project repository",detail:"Source code and releases",url:links.repo},
  {title:"Documentation",detail:"Setup and contributor guides",url:links.docs},
  {title:"Landing page",detail:"Open the Gitakosha reader",url:links.home},
  {title:"Report an issue",detail:"Feedback and suggestions",url:links.feedback},
];

function support(mobile) {
  const c = light;
  const width = mobile ? 390 : 1200;
  const margin = mobile ? 20 : 80;
  const content = width - margin * 2;
  const p = scene(mobile?"Support page / Mobile":"Support page / Desktop",width,mobile?1430:1000,mobile?1264:0,0,c.bg);

  p.box("Navigation background",0,0,width,72,c.surface);
  p.box("Navigation rule",0,71,width,1,c.border);
  p.box("Brand tile",margin,20,32,32,c.soft,8);
  p.text("✦",margin+7,23,22,17,c.strong,{weight:600});
  p.text("Gitakosha",margin+45,20,180,24,c.ink,{family:serif,weight:600,url:links.home});
  p.text("Read the Gītā ↗",width-margin-121,27,121,14,c.strong,{weight:600,url:links.home});

  const heroY = mobile ? 96 : 104;
  p.box("Support introduction",margin,heroY,content,mobile?290:310,c.soft,16,c.border);
  const heroX = margin+(mobile?24:40);
  p.text("SUPPORT GITAKOSHA",heroX,heroY+(mobile?26:40),250,12,c.strong,{weight:700});
  p.text(mobile?"Help keep the\nGītā accessible.":"Help keep the Gītā\naccessible.",heroX,heroY+(mobile?53:71),mobile?302:555,mobile?46:69,c.ink,{family:serif,weight:600,line:0.96});
  p.text("Support the hosting and maintenance behind this open-source Bhagavad Gītā reader.",heroX,heroY+(mobile?166:220),mobile?287:470, mobile?16:17,c.muted,{line:1.48});
  if (!mobile) {
    const panelX = 724;
    p.box("Featured verse panel",panelX,heroY+28,368,254,c.surface,14,c.border);
    p.text("FROM THE GĪTĀ",panelX+24,heroY+52,285,11,c.strong,{weight:700});
    p.text("“"+quote+"”",panelX+24,heroY+79,315,33,c.ink,{family:serif,line:1.1});
    p.box("Featured verse rule",panelX+24,heroY+218,320,1,c.border);
    p.text(verse+" ↗",panelX+24,heroY+232,280,13,c.strong,{weight:600,url:links.verse});
  }

  const sectionY = mobile ? 416 : 448;
  p.text("Ways to give",margin,sectionY,content,mobile?30:34,c.ink,{family:serif,weight:600});
  const gap=16, cardW=mobile?content:(content-gap*2)/3;
  actions.forEach((action,i)=>{
    const x=margin+(mobile?0:i*(cardW+gap)), y=sectionY+52+(mobile?i*184:0);
    p.box(action.title+" card",x,y,cardW,mobile?168:218,c.surface,12,c.border);
    p.box("Action icon tile",x+16,y+16,34,34,c.soft,8);
    p.text(action.icon,x+22,y+18,23,18,c.strong);
    p.text(action.title,x+(mobile?60:16),y+(mobile?17:60),cardW-(mobile?76:32),mobile?25:29,c.ink,{family:serif,weight:600});
    p.text(action.detail,x+16,y+(mobile?58:98),cardW-32,14,c.muted,{line:1.4});
    const buttonY=y+(mobile?106:154);
    p.box(action.button+" · destination pending",x+16,buttonY,cardW-32,44,i===0?c.strong:c.alt,7,i===0?undefined:c.border);
    p.text(action.button+" ↗",x+30,buttonY+12,cardW-61,14,i===0?c.surface:c.strong,{weight:600});
  });

  const projectY=mobile?1030:752;
  p.text("Explore the project",margin,projectY,content,mobile?30:34,c.ink,{family:serif,weight:600});
  const tileW=mobile?content:(content-16)/2;
  resources.forEach((item,i)=>{
    const x=margin+(mobile?0:i%2*(tileW+16)), y=projectY+51+(mobile?i:Math.floor(i/2))*72;
    p.box(item.title+" link",x,y,tileW,64,c.surface,8,c.border,item.url);
    p.text(item.title,x+14,y+8,tileW-60,15,c.ink,{weight:600,url:item.url});
    p.text(item.detail,x+14,y+31,tileW-60,12,c.muted,{url:item.url});
    p.text("↗",x+tileW-34,y+21,20,15,c.strong,{url:item.url});
  });
  const footY=mobile?1389:965;
  p.box("Footer rule",margin,footY-11,content,1,c.border);
  p.text("Gitakosha · Open-source Bhagavad Gītā reader",margin,footY,content,12,c.muted);
}

function widget(mobile,theme) {
  const c=theme==="Light"?light:dark;
  const p=scene("Daily quote / "+(mobile?"Mobile":"Desktop")+" / "+theme,mobile?360:672,mobile?256:286,mobile?736:0,theme==="Light"?1510:1860,c.surface);
  const w=mobile?360:672, m=mobile?20:28;
  p.box("Widget surface and link to verse",0,0,w,mobile?256:286,c.surface,20,c.border,links.verse);
  p.box("Brand tile",m,20,30,30,c.soft,8);
  p.text("✦",m+7,23,19,16,c.strong,{weight:600});
  p.text("QUOTE OF THE DAY",m+40,26,w-m-70,11,c.strong,{weight:700});
  p.text("“",m,mobile?60:62,34,mobile?45:55,c.gold,{family:serif});
  p.text(mobile?quote:fullQuote,m+29,mobile?67:70,w-(m*2)-29,mobile?27:32,c.ink,{family:serif,line:1.12});
  const divider=mobile?193:222;
  p.box("Verse divider",m,divider,w-2*m,1,c.border);
  p.text(verse,m,divider+20,mobile?168:300,mobile?12:14,c.muted,{weight:600,url:links.verse});
  p.box("Read verse action",w-m-(mobile?124:145),divider+9,mobile?124:145,44,c.soft,7,undefined,links.verse);
  p.text("Read full verse ↗",w-m-(mobile?113:130),divider+22,mobile?109:120,mobile?12:13,c.strong,{weight:600,url:links.verse});
}

support(false);
support(true);
for (const theme of ["Light","Dark"]) {
  widget(false,theme);
  widget(true,theme);
}

async function createPenpotBoards(penpot) {
  if (penpot.currentFile.pages.some(page=>page.name===designPageName)) {
    return {status:"already exists",page:designPageName};
  }
  const page=penpot.createPage();
  page.name=designPageName;
  await penpot.openPage(page);
  const fill = color => [{fillColor:color,fillOpacity:1}];
  const result = [];
  for (const model of boards) {
    const board=penpot.createBoard();
    board.name=model.name;
    board.resize(model.w,model.h);
    board.x=model.x;
    board.y=model.y;
    board.fills=fill(model.fill);
    if (model.name.startsWith("Daily quote")) {
      board.borderRadius=20;
      board.addInteraction("click",{type:"open-url",url:links.verse});
    }
    for (const layer of model.shapes) {
      const shape=layer.kind==="text"?penpot.createText(layer.value):penpot.createRectangle();
      board.appendChild(shape);
      shape.name=layer.name;
      shape.x=board.x+layer.x;
      shape.y=board.y+layer.y;
      shape.fills=fill(layer.fill);
      if (layer.kind==="text") {
        const font=penpot.fonts.findByName(layer.family);
        const variant=font?.variants.find(v=>String(v.fontWeight)===String(layer.weight) && v.fontStyle!=="italic");
        font?.applyToText(shape,variant);
        shape.fontSize=String(layer.size);
        shape.lineHeight=String(layer.line);
        shape.resize(layer.w,layer.size*layer.line*2);
        shape.growType="auto-height";
      } else {
        shape.resize(layer.w,layer.h);
        shape.borderRadius=layer.r;
        if (layer.border) shape.strokes=[{strokeColor:layer.border,strokeOpacity:1,strokeWidth:1,strokeAlignment:"inner",strokeStyle:"solid"}];
      }
      if (layer.url) shape.addInteraction("click",{type:"open-url",url:layer.url});
    }
    result.push({id:board.id,name:board.name,layers:board.children.length});
  }
  return {status:"created",fileId:penpot.currentFile.id,pageId:page.id,boards:result};
}

// The local plugin entry point. The MCP tool calls createPenpotBoards directly.
if (typeof penpot !== "undefined") {
  penpot.ui.open("Gitakosha design boards", "http://localhost:9403/import.html", {width:380,height:180});
  penpot.ui.onMessage(async message => {
    if (message !== "create-designs") return;
    try {
      const result = await createPenpotBoards(penpot);
      const status = result.status === "created"
        ? "Added six editable boards to Support & Daily Quote."
        : "Support & Daily Quote already exists in this file.";
      penpot.ui.sendMessage(status);
    } catch (error) {
      penpot.ui.sendMessage(String(error));
    }
  });
}
