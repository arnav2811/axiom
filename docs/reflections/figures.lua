-- Keep the same GitLab evidence paths in Markdown and in the printed journey.
function Figure(f)
  local image = f.content[1].content[1]
  local caption = pandoc.utils.stringify(f.caption.long)
  return pandoc.RawBlock('latex', '\\begin{center}\\includegraphics[height=5.9cm,width=.82\\linewidth,keepaspectratio]{' .. image.src .. '}\\par{\\sffamily ' .. caption .. '}\\end{center}')
end
